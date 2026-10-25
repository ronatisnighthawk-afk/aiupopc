"""AI 帮写与分镜拆解：用文本模型把一句话扩写成专业视频提示词，或把故事拆成分镜。"""
import json
import re

from . import newapi

ENHANCE_SYSTEM = """你是短视频导演和 AI 视频提示词专家，为火山引擎 Seedance 视频模型写提示词。
把用户的想法改写成一段可以直接用于生成视频的中文提示词，要求：
1. 结构：主体（外观细节）+ 动作与变化 + 场景与环境 + 镜头语言（景别、运镜）+ 光线与氛围 + 画面风格。
2. 动作要具体、有先后顺序，避免空泛形容词；镜头语言用推、拉、摇、移、跟、环绕、俯拍、航拍等常用说法。
3. 如果是“图生视频”或“首尾帧”，图片里已经有的外观不要重复描述，重点写动作、镜头和氛围的变化。
4. 需要人物说话时，把台词用中文引号写出来，并说明语气。
5. 只输出提示词正文，不要标题、解释或分点，控制在 150–260 字。"""

STORYBOARD_SYSTEM = """你是短剧与漫剧分镜导演。根据用户提供的故事，拆成连续的视频分镜，供 AI 视频模型逐镜生成。
要求：
1. 输出严格的 JSON 数组，不要任何多余文字。每个元素：{"title": "镜头小标题（8 字以内）", "prompt": "该镜头的视频提示词", "duration": 秒数}
2. 每个 prompt 独立完整：写清主体外观（保持全片人物、服装、场景一致）、动作、场景、景别与运镜、光线氛围和画面风格，80–180 字。
3. 镜头之间要有叙事衔接，景别有变化（远景、中景、近景、特写交替）。
4. duration 取 4–10 之间的整数，按镜头内容长短给出。
5. 有台词时直接写进 prompt，用中文引号，并说明说话人和语气。"""


def _clean(text: str) -> str:
    text = (text or "").strip()
    text = re.sub(r"^```[a-zA-Z]*\s*|\s*```$", "", text).strip()
    return text.strip("“”\"' \n")


async def enhance(key: str, prompt: str, mode: str = "t2v", style: str = "") -> str:
    hint = {"t2v": "文生视频", "i2v": "图生视频（已有首帧图片）", "flf": "首尾帧（已有首帧和尾帧图片）",
            "ref": "全能参考（已有参考图或参考视频）"}.get(mode, "文生视频")
    user = "生成方式：%s\n%s想法：%s" % (hint, ("画面风格偏好：%s\n" % style) if style else "", prompt.strip() or "随机给一个有画面感的创意")
    text = await newapi.chat(key, [{"role": "system", "content": ENHANCE_SYSTEM}, {"role": "user", "content": user}],
                             temperature=0.8, max_tokens=800)
    return _clean(text)


async def storyboard(key: str, story: str, shots: int = 6, style: str = "") -> list:
    user = "故事：%s\n镜头数：%d 个左右\n%s" % (story.strip(), shots, ("整体画面风格：%s" % style) if style else "")
    text = await newapi.chat(key, [{"role": "system", "content": STORYBOARD_SYSTEM}, {"role": "user", "content": user}],
                             temperature=0.7, max_tokens=3000)
    raw = _clean(text)
    start, end = raw.find("["), raw.rfind("]")
    if start < 0 or end <= start:
        raise ValueError("分镜生成失败，请换个说法再试一次")
    try:
        items = json.loads(raw[start:end + 1])
    except ValueError:
        raise ValueError("分镜生成失败，请再试一次")
    out = []
    for item in items[:16]:
        if not isinstance(item, dict) or not str(item.get("prompt") or "").strip():
            continue
        try:
            duration = int(item.get("duration") or 5)
        except (TypeError, ValueError):
            duration = 5
        out.append({
            "title": str(item.get("title") or "镜头 %d" % (len(out) + 1))[:16],
            "prompt": str(item["prompt"]).strip()[:600],
            "duration": min(max(duration, 4), 15),
            "job_id": None,
        })
    if not out:
        raise ValueError("分镜生成失败，请再试一次")
    return out
