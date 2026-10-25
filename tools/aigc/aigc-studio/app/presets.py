"""模型目录与请求体构造（Seedance 2.x，火山方舟）。

new-api 的豆包插件会把 metadata 合并进上游请求体，metadata.content 里的素材原样带上角色：
  first_frame / last_frame        首帧、首尾帧（不能和参考素材混用）
  reference_image                 参考图，最多 9 张
  reference_video                 参考视频，最多 3 段（每段 2–15 秒）
  reference_audio                 参考音频，最多 3 段（必须同时有图或视频）
其他上游参数：resolution / ratio / duration（4–15，-1 为智能时长）/ seed / watermark /
generate_audio（默认开）/ return_last_frame（返回尾帧，用于续写下一段）。
2.0 系列不支持 camera_fixed、draft 等 1.x 参数。
"""

RATIOS = [
    {"value": "adaptive", "label": "智能"},
    {"value": "16:9", "label": "16:9"},
    {"value": "9:16", "label": "9:16"},
    {"value": "1:1", "label": "1:1"},
    {"value": "4:3", "label": "4:3"},
    {"value": "3:4", "label": "3:4"},
    {"value": "21:9", "label": "21:9"},
]
RATIO_VALUES = {r["value"] for r in RATIOS}

MIN_DURATION, MAX_DURATION = 4, 15

MODELS = [
    {
        "id": "doubao-seedance-2-5-260628", "label": "Seedance 2.5", "badge": "旗舰",
        "desc": "画质与运动表现最好，原生音画同步，适合正片",
        "resolutions": ["480p", "720p", "1080p"], "default_resolution": "1080p",
    },
    {
        "id": "doubao-seedance-2-0-260128", "label": "Seedance 2.0", "badge": "",
        "desc": "多镜头叙事，同步生成对白与音效",
        "resolutions": ["480p", "720p", "1080p"], "default_resolution": "720p",
    },
    {
        "id": "doubao-seedance-2-0-fast-260128", "label": "Seedance 2.0 Fast", "badge": "快速",
        "desc": "出片更快、单价更低，适合反复试稿",
        "resolutions": ["480p", "720p"], "default_resolution": "720p",
    },
    {
        "id": "doubao-seedance-2-0-mini-260615", "label": "Seedance 2.0 Mini", "badge": "经济",
        "desc": "批量试稿性价比最高",
        "resolutions": ["480p", "720p"], "default_resolution": "480p",
    },
]
BY_ID = {m["id"]: m for m in MODELS}

MODES = {
    "t2v": "文生视频",
    "i2v": "图生视频",
    "flf": "首尾帧",
    "ref": "全能参考",
}

LIMITS = {"reference_image": 9, "reference_video": 3, "reference_audio": 3}


def catalog(available: set = None) -> list:
    out = []
    for m in MODELS:
        item = dict(m)
        item["available"] = available is None or m["id"] in available
        item["min_duration"], item["max_duration"] = MIN_DURATION, MAX_DURATION
        out.append(item)
    return out


def build_payload(model_id: str, mode: str, form: dict, media: dict) -> dict:
    """把表单翻译成 new-api /v1/video/generations 的请求体。

    media: {"first_frame": url, "last_frame": url, "reference_image": [urls],
            "reference_video": [urls], "reference_audio": [urls]}
    """
    m = BY_ID.get(model_id)
    if not m:
        raise ValueError("未知模型：%s" % model_id)
    if mode not in MODES:
        raise ValueError("未知的生成方式：%s" % mode)

    prompt = (form.get("prompt") or "").strip()
    if len(prompt) > 2000:
        raise ValueError("提示词太长了，请控制在 2000 字以内")

    content = []
    if mode == "t2v":
        if not prompt:
            raise ValueError("文生视频需要填写提示词")
    elif mode in ("i2v", "flf"):
        if not media.get("first_frame"):
            raise ValueError("请上传首帧图片")
        content.append({"type": "image_url", "image_url": {"url": media["first_frame"]}, "role": "first_frame"})
        if mode == "flf":
            if not media.get("last_frame"):
                raise ValueError("首尾帧模式还需要上传尾帧图片")
            content.append({"type": "image_url", "image_url": {"url": media["last_frame"]}, "role": "last_frame"})
    else:  # ref
        images = media.get("reference_image") or []
        videos = media.get("reference_video") or []
        audios = media.get("reference_audio") or []
        for role, items in (("reference_image", images), ("reference_video", videos), ("reference_audio", audios)):
            if len(items) > LIMITS[role]:
                raise ValueError("%s最多 %d 个" % ({"reference_image": "参考图", "reference_video": "参考视频",
                                                  "reference_audio": "参考音频"}[role], LIMITS[role]))
        if not images and not videos:
            raise ValueError("全能参考至少需要一张参考图或一段参考视频")
        for url in images:
            content.append({"type": "image_url", "image_url": {"url": url}, "role": "reference_image"})
        for url in videos:
            content.append({"type": "video_url", "video_url": {"url": url}, "role": "reference_video"})
        for url in audios:
            content.append({"type": "audio_url", "audio_url": {"url": url}, "role": "reference_audio"})
        if not prompt:
            raise ValueError("全能参考需要用提示词说明怎么使用这些素材")

    resolution = form.get("resolution") or m["default_resolution"]
    if resolution not in m["resolutions"]:
        raise ValueError("%s 支持的分辨率为 %s" % (m["label"], " / ".join(m["resolutions"])))
    ratio = form.get("ratio") or "adaptive"
    if ratio not in RATIO_VALUES:
        raise ValueError("不支持的画面比例：%s" % ratio)
    if ratio == "adaptive" and mode == "t2v":
        ratio = "16:9"

    metadata = {
        "resolution": resolution,
        "ratio": ratio,
        # 按《人工智能生成合成内容标识办法》：生成的视频一律带显式「AI 生成」标识，用户不能关闭
        "watermark": True,
        "generate_audio": bool(form.get("audio", True)),
        "return_last_frame": True,
    }
    if content:
        metadata["content"] = content
    seed = form.get("seed")
    if seed not in (None, "", -1, "-1"):
        try:
            metadata["seed"] = int(seed)
        except (TypeError, ValueError):
            raise ValueError("种子需要是整数")

    payload = {"model": model_id, "prompt": prompt, "metadata": metadata}
    duration = int(form.get("duration") or 5)
    if duration == -1:
        metadata["duration"] = -1
    elif MIN_DURATION <= duration <= MAX_DURATION:
        payload["seconds"] = str(duration)
    else:
        raise ValueError("时长需要在 %d–%d 秒之间" % (MIN_DURATION, MAX_DURATION))
    return payload
