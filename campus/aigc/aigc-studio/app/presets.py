"""模型目录 + 请求体构造。

参数映射依据 new-api 两个任务插件的实际实现：
  plugins/tasks/doubao/plugin.js  -> Seedance（火山方舟 Ark）
  plugins/tasks/jimeng/plugin.js  -> 即梦（火山引擎 visual API）

两边都声明了 protocols: [..., "openai_video"]，所以统一走
  POST /v1/video/generations         -> {task_id, status}
  GET  /v1/video/generations/{id}    -> {task_id, status, url, format, metadata}
"""

ASPECT_RATIOS = ["16:9", "9:16", "1:1", "4:3", "3:4", "21:9"]

# 即梦 req_key 由插件按参考图数量自动改写（convertedReqKey）：
#   jimeng_vgfm_t2v_l20 + 有图 -> jimeng_vgfm_i2v_l20
#   jimeng_v30*  + 0 图 -> jimeng_t2v_v30*
#                + 1 图 -> jimeng_i2v_first_v30*       （首帧）
#                + 2 图 -> jimeng_i2v_first_tail_v30*  （首尾帧）
#   jimeng_v30_pro      -> jimeng_ti2v_v30_pro
# 时长：v30 系列 frames 121=5s / 241=10s；L2.0 固定 5s。

MODELS = [
    # ---------------- Seedance / 豆包（火山方舟） ----------------
    {
        "id": "doubao-seedance-2-5-260628", "vendor": "seedance", "label": "Seedance 2.5",
        "group": "Seedance（火山方舟）", "badge": "最新",
        "durations": [3, 4, 5, 6, 8, 10, 12, 15], "default_duration": 5,
        "resolutions": ["480p", "720p", "1080p", "4k"], "default_resolution": "1080p",
        "ratios": ASPECT_RATIOS, "max_images": 9,
        "note": "多模态参考（图/视频/音频），原生音画同步",
    },
    {
        "id": "doubao-seedance-2-0-260128", "vendor": "seedance", "label": "Seedance 2.0",
        "group": "Seedance（火山方舟）",
        "durations": [3, 4, 5, 6, 8, 10, 12, 15], "default_duration": 5,
        "resolutions": ["480p", "720p", "1080p", "4k"], "default_resolution": "1080p",
        "ratios": ASPECT_RATIOS, "max_images": 9,
        "note": "标准版，多镜头叙事 + 同步音频",
    },
    {
        "id": "doubao-seedance-2-0-fast-260128", "vendor": "seedance", "label": "Seedance 2.0 Fast",
        "group": "Seedance（火山方舟）",
        "durations": [3, 4, 5, 6, 8, 10, 12, 15], "default_duration": 5,
        "resolutions": ["480p", "720p", "1080p", "4k"], "default_resolution": "720p",
        "ratios": ASPECT_RATIOS, "max_images": 9,
        "note": "快速版，出片更快、单价更低",
    },
    {
        "id": "doubao-seedance-2-0-mini-260615", "vendor": "seedance", "label": "Seedance 2.0 Mini",
        "group": "Seedance（火山方舟）",
        "durations": [3, 4, 5, 6, 8, 10], "default_duration": 5,
        "resolutions": ["480p", "720p", "1080p"], "default_resolution": "720p",
        "ratios": ASPECT_RATIOS, "max_images": 9,
        "note": "轻量版，批量试镜性价比最高",
    },
    {
        "id": "doubao-seedance-1-5-pro-251215", "vendor": "seedance", "label": "Seedance 1.5 Pro",
        "group": "Seedance（火山方舟）",
        "durations": [5, 10], "default_duration": 5,
        "resolutions": ["480p", "720p", "1080p", "4k"], "default_resolution": "1080p",
        "ratios": ASPECT_RATIOS, "max_images": 4,
    },
    {
        "id": "doubao-seedance-1-0-pro-250528", "vendor": "seedance", "label": "Seedance 1.0 Pro",
        "group": "Seedance（火山方舟）",
        "durations": [5, 10], "default_duration": 5,
        "resolutions": ["480p", "720p", "1080p"], "default_resolution": "1080p",
        "ratios": ASPECT_RATIOS, "max_images": 2,
    },
    {
        "id": "doubao-seedance-1-0-lite-t2v", "vendor": "seedance", "label": "Seedance 1.0 Lite 文生",
        "group": "Seedance（火山方舟）",
        "durations": [5, 10], "default_duration": 5,
        "resolutions": ["480p", "720p", "1080p"], "default_resolution": "720p",
        "ratios": ASPECT_RATIOS, "max_images": 0,
        "note": "纯文生视频，不吃参考图",
    },
    {
        "id": "doubao-seedance-1-0-lite-i2v", "vendor": "seedance", "label": "Seedance 1.0 Lite 图生",
        "group": "Seedance（火山方舟）",
        "durations": [5, 10], "default_duration": 5,
        "resolutions": ["480p", "720p", "1080p"], "default_resolution": "720p",
        "ratios": ASPECT_RATIOS, "max_images": 2, "requires_image": True,
        "note": "图生视频专用，必须给参考图",
    },
    # ---------------- 即梦（火山引擎 visual API） ----------------
    {
        "id": "jimeng_v30_pro", "vendor": "jimeng", "label": "即梦 3.0 Pro",
        "group": "即梦（火山引擎）", "badge": "推荐",
        "durations": [5, 10], "default_duration": 5,
        "resolutions": [], "ratios": ASPECT_RATIOS, "max_images": 2,
        "note": "图文生视频 Pro，req_key 自动转 jimeng_ti2v_v30_pro",
    },
    {
        "id": "jimeng_v30_1080p", "vendor": "jimeng", "label": "即梦 3.0 1080P",
        "group": "即梦（火山引擎）",
        "durations": [5, 10], "default_duration": 5,
        "resolutions": [], "ratios": ASPECT_RATIOS, "max_images": 2,
        "note": "0图=文生 / 1图=首帧 / 2图=首尾帧，自动切 req_key",
    },
    {
        "id": "jimeng_v30", "vendor": "jimeng", "label": "即梦 3.0 720P",
        "group": "即梦（火山引擎）",
        "durations": [5, 10], "default_duration": 5,
        "resolutions": [], "ratios": ASPECT_RATIOS, "max_images": 2,
        "note": "0图=文生 / 1图=首帧 / 2图=首尾帧，自动切 req_key",
    },
    {
        "id": "jimeng_vgfm_t2v_l20", "vendor": "jimeng", "label": "即梦 S2.0 Pro",
        "group": "即梦（火山引擎）",
        "durations": [5], "default_duration": 5,
        "resolutions": [], "ratios": ASPECT_RATIOS, "max_images": 1,
        "note": "时长固定 5 秒；给图自动转 jimeng_vgfm_i2v_l20",
    },
]

BY_ID = {m["id"]: m for m in MODELS}


def catalog() -> list:
    """按 group 归拢，供前端渲染下拉。"""
    groups = {}
    order = []
    for m in MODELS:
        if m["group"] not in groups:
            groups[m["group"]] = []
            order.append(m["group"])
        groups[m["group"]].append(m)
    return [{"group": g, "models": groups[g]} for g in order]


def build_payload(model_id: str, form: dict, images: list) -> dict:
    """把界面表单翻译成 new-api /v1/video/generations 的请求体。

    images: [{"kind": "url"|"b64", "value": str, "mime": str}]

    两家厂商对图片编码的要求不一样，分开处理：
      Seedance -> Ark content[].image_url.url，收 data URI
      即梦     -> image_urls（http 直链）或 binary_data_base64（裸 base64）
    """
    m = BY_ID.get(model_id)
    if not m:
        raise ValueError("未知模型: " + str(model_id))

    prompt = (form.get("prompt") or "").strip()
    if not prompt and not images:
        raise ValueError("提示词和参考图至少要给一个")
    if m.get("requires_image") and not images:
        raise ValueError(m["label"] + " 是图生视频专用模型，必须上传参考图")
    if m["max_images"] and len(images) > m["max_images"]:
        raise ValueError(
            "%s 最多接受 %d 张参考图，当前 %d 张" % (m["label"], m["max_images"], len(images))
        )
    if not m["max_images"] and images:
        raise ValueError(m["label"] + " 不支持参考图")

    duration = int(form.get("duration") or m["default_duration"])
    if m["durations"] and duration not in m["durations"]:
        raise ValueError(
            "%s 支持的时长为 %s 秒，收到 %d" % (m["label"], m["durations"], duration)
        )

    payload = {"model": model_id, "prompt": prompt, "seconds": str(duration)}
    metadata = {}

    if m["vendor"] == "seedance":
        # Ark 侧参数直接放 metadata，插件会 Object.assign 进上游请求体
        resolution = form.get("resolution") or m.get("default_resolution")
        if resolution:
            metadata["resolution"] = resolution
        ratio = form.get("ratio")
        if ratio and ratio in ASPECT_RATIOS:
            metadata["ratio"] = ratio
        if form.get("camera_fixed"):
            metadata["camerafixed"] = True
        metadata["watermark"] = bool(form.get("watermark"))
        payload["images"] = [
            i["value"] if i["kind"] == "url" else "data:%s;base64,%s" % (i["mime"], i["value"])
            for i in images
        ]
    else:  # jimeng
        ratio = form.get("ratio")
        if ratio and ratio in ASPECT_RATIOS:
            metadata["aspect_ratio"] = ratio
        urls = [i["value"] for i in images if i["kind"] == "url"]
        b64s = [i["value"] for i in images if i["kind"] == "b64"]
        if urls and b64s:
            raise ValueError("即梦不支持图片直链和本地上传混用，请统一成一种")
        if urls:
            payload["images"] = urls
        elif b64s:
            payload["images"] = b64s

    seed = form.get("seed")
    if seed not in (None, "", -1, "-1"):
        metadata["seed"] = int(seed)

    if metadata:
        payload["metadata"] = metadata
    return payload
