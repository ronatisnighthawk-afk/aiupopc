"""素材与成片处理：校验上传、生成封面、读取时长，以及分镜合成（ffmpeg）。"""
import asyncio
import json
import logging
import shutil
import subprocess
import uuid
from pathlib import Path

from PIL import Image, ImageOps

from . import config

log = logging.getLogger("studio.media")

# 页面上的显式提示（《人工智能生成合成内容标识办法》：内容周边显著标识）。
# 画面右下角的「AI 生成」水印由上游 watermark 强制打上；文件里的隐式标识见 aigc_label_args。
# 门户展厅的说明文字由门户在同步时自己写（来源 aigc），这里只保证 AIGC 作品页、卡片、详情用同一句。
AIGC_BADGE = "AI 生成"
AIGC_BADGE_TITLE = "本内容由人工智能生成"
AIGC_NOTE = "本作品由 AIupOPC AIGC 创作平台使用 AI 生成，已通过平台审核。"

IMAGE_MIME = {"image/png": ".png", "image/jpeg": ".jpg", "image/webp": ".webp", "image/bmp": ".bmp", "image/gif": ".gif"}
VIDEO_MIME = {"video/mp4": ".mp4", "video/quicktime": ".mov", "video/webm": ".webm"}
AUDIO_MIME = {"audio/mpeg": ".mp3", "audio/mp3": ".mp3", "audio/wav": ".wav", "audio/x-wav": ".wav",
              "audio/wave": ".wav", "audio/aac": ".aac", "audio/mp4": ".m4a", "audio/x-m4a": ".m4a"}
EXT_KIND = {
    ".png": "image", ".jpg": "image", ".jpeg": "image", ".webp": "image", ".bmp": "image", ".gif": "image",
    ".mp4": "video", ".mov": "video", ".webm": "video",
    ".mp3": "audio", ".wav": "audio", ".aac": "audio", ".m4a": "audio",
}


class MediaError(Exception):
    pass


def random_name(ext: str) -> str:
    return uuid.uuid4().hex[:20] + ext


def path_of(name: str) -> Path:
    return config.FILES / name


def public_url(name: str) -> str:
    return "%s/files/%s" % (config.PUBLIC_URL, name)


def kind_of(filename: str, mime: str) -> str:
    if mime in IMAGE_MIME:
        return "image"
    if mime in VIDEO_MIME:
        return "video"
    if mime in AUDIO_MIME:
        return "audio"
    return EXT_KIND.get(Path(filename or "").suffix.lower(), "")


def probe(path: Path) -> dict:
    """读取时长、分辨率、有没有音轨"""
    try:
        out = subprocess.run(
            ["ffprobe", "-v", "error", "-show_entries", "format=duration:stream=codec_type,width,height",
             "-of", "json", str(path)],
            capture_output=True, text=True, timeout=30, check=True,
        ).stdout
        data = json.loads(out)
    except Exception as e:
        raise MediaError("无法识别这个文件：%s" % e)
    info = {"duration": float((data.get("format") or {}).get("duration") or 0), "width": 0, "height": 0, "has_audio": False}
    for s in data.get("streams") or []:
        if s.get("codec_type") == "video" and not info["width"]:
            info["width"], info["height"] = int(s.get("width") or 0), int(s.get("height") or 0)
        if s.get("codec_type") == "audio":
            info["has_audio"] = True
    return info


def make_poster(video: Path, poster: Path, at: float = 0.1) -> bool:
    try:
        subprocess.run(
            ["ffmpeg", "-y", "-loglevel", "error", "-ss", str(at), "-i", str(video), "-frames:v", "1",
             "-vf", "scale='min(960,iw)':-2", "-q:v", "4", str(poster)],
            capture_output=True, timeout=60, check=True,
        )
        return poster.exists() and poster.stat().st_size > 0
    except Exception:
        return False


def save_image(raw: bytes, mime: str) -> dict:
    """参考图：校验尺寸比例（与 Seedance 2.0 输入要求一致），统一转成 JPEG / PNG"""
    if len(raw) > config.MAX_IMAGE_BYTES:
        raise MediaError("图片不能超过 30MB")
    tmp = path_of(random_name(".tmp"))
    tmp.write_bytes(raw)
    try:
        with Image.open(tmp) as img:
            img = ImageOps.exif_transpose(img)
            w, h = img.size
            if min(w, h) < 300 or max(w, h) > 6000:
                raise MediaError("图片边长需要在 300–6000 像素之间，当前 %d×%d" % (w, h))
            if not 0.4 <= w / h <= 2.5:
                raise MediaError("图片宽高比需要在 2:5 到 5:2 之间")
            has_alpha = img.mode in ("RGBA", "LA", "P")
            name = random_name(".png" if has_alpha else ".jpg")
            if has_alpha:
                img.convert("RGBA").save(path_of(name), "PNG", optimize=True)
            else:
                img.convert("RGB").save(path_of(name), "JPEG", quality=92)
    except MediaError:
        raise
    except Exception:
        raise MediaError("无法识别这张图片，请换 JPG 或 PNG")
    finally:
        tmp.unlink(missing_ok=True)
    return {"file": name, "width": w, "height": h, "mime": "image/png" if has_alpha else "image/jpeg"}


def save_video(raw: bytes, ext: str) -> dict:
    if len(raw) > config.MAX_VIDEO_BYTES:
        raise MediaError("参考视频不能超过 50MB")
    name = random_name(ext if ext in (".mp4", ".mov", ".webm") else ".mp4")
    path_of(name).write_bytes(raw)
    try:
        info = probe(path_of(name))
        if not 2 <= info["duration"] <= 15.5:
            raise MediaError("参考视频时长需要在 2–15 秒之间，当前 %.1f 秒" % info["duration"])
    except MediaError:
        path_of(name).unlink(missing_ok=True)
        raise
    poster = random_name(".jpg")
    return {"file": name, "poster": poster if make_poster(path_of(name), path_of(poster)) else None,
            "width": info["width"], "height": info["height"], "duration": info["duration"]}


def save_audio(raw: bytes, ext: str) -> dict:
    if len(raw) > config.MAX_AUDIO_BYTES:
        raise MediaError("参考音频不能超过 15MB")
    name = random_name(ext if ext in (".mp3", ".wav", ".aac", ".m4a") else ".mp3")
    path_of(name).write_bytes(raw)
    try:
        info = probe(path_of(name))
        if not 1 <= info["duration"] <= 15.5:
            raise MediaError("参考音频时长需要在 1–15 秒之间，当前 %.1f 秒" % info["duration"])
    except MediaError:
        path_of(name).unlink(missing_ok=True)
        raise
    return {"file": name, "duration": info["duration"]}


def aigc_label_payload(produce_id: str) -> dict:
    """隐式标识正文（GB 45438-2025）：Label=1 表示人工智能生成"""
    return {
        "Label": "1",
        "ContentProducer": config.AIGC_PRODUCER,
        "ProduceID": produce_id,
        "ReservedCode1": "",
        "ContentPropagator": config.AIGC_PRODUCER,
        "PropagateID": produce_id,
        "ReservedCode2": "",
    }


def aigc_label_args(produce_id: str) -> list:
    """AI 生成内容隐式标识（《人工智能生成合成内容标识办法》、GB 45438-2025）：写进视频文件元数据"""
    label = json.dumps(aigc_label_payload(produce_id), ensure_ascii=False, separators=(",", ":"))
    return ["-metadata", "AIGC=" + label, "-metadata", "comment=AI 生成（%s）" % config.AIGC_PRODUCER,
            "-movflags", "+faststart+use_metadata_tags"]


def public_marks(job: dict) -> dict:
    """对外展示字段。生成成功才带标识；进行中、失败的还没有成片。"""
    if (job or {}).get("status") != "succeeded":
        return {"aigc_label": "", "aigc_label_title": "", "aigc_note": "",
                "aigc_producer": "", "aigc_produce_id": ""}
    return {
        "aigc_label": AIGC_BADGE,
        "aigc_label_title": AIGC_BADGE_TITLE,
        "aigc_note": AIGC_NOTE,
        "aigc_producer": config.AIGC_PRODUCER,
        "aigc_produce_id": job["id"],
    }


def read_aigc_label(path: Path) -> dict:
    """读出文件里的 AIGC 隐式标识；没有或解析不了时返回空字典"""
    try:
        out = subprocess.run(
            ["ffprobe", "-v", "error", "-show_entries", "format_tags=AIGC", "-of", "json", str(path)],
            capture_output=True, text=True, timeout=30, check=True,
        ).stdout
        tags = (json.loads(out).get("format") or {}).get("tags") or {}
        raw = tags.get("AIGC") or tags.get("aigc") or ""
        data = json.loads(raw) if raw else {}
        return data if isinstance(data, dict) else {}
    except Exception:
        return {}


def label_matches(path: Path, produce_id: str) -> bool:
    data = read_aigc_label(path)
    expect = aigc_label_payload(produce_id)
    return all(data.get(k) == expect[k] for k in ("Label", "ContentProducer", "ProduceID", "ContentPropagator", "PropagateID"))


def add_aigc_label(path: Path, produce_id: str) -> bool:
    """给已有视频补写隐式标识（只换封装、不重新编码）；写不上时保留原文件。
    已经写对的直接返回，方便启动时补写扫过旧文件。"""
    if not path.is_file():
        return False
    if label_matches(path, produce_id):
        return True
    tmp = path.with_name(path.stem + ".label" + path.suffix)
    try:
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", str(path), "-map", "0", "-c", "copy",
                        *aigc_label_args(produce_id), str(tmp)],
                       capture_output=True, timeout=120, check=True)
        if tmp.is_file() and tmp.stat().st_size > 0 and label_matches(tmp, produce_id):
            tmp.replace(path)
            return True
        log.warning("隐式标识写入后读不回来：%s", path.name)
    except subprocess.CalledProcessError as e:
        err = e.stderr.decode("utf-8", "replace") if isinstance(e.stderr, bytes) else (e.stderr or "")
        log.warning("隐式标识写入失败 %s：%s", path.name, err[-300:])
    except Exception as e:
        log.warning("隐式标识写入失败 %s：%s", path.name, e)
    finally:
        tmp.unlink(missing_ok=True)
    return False


def delete_files(*names) -> None:
    for name in names:
        if name:
            path_of(name).unlink(missing_ok=True)


# ------------------------------------------------------------------ 分镜合成

def _normalize(src: Path, dst: Path, width: int, height: int) -> None:
    """统一分辨率、帧率和音轨，保证可以无缝拼接；没有音轨的补一段静音"""
    info = probe(src)
    vf = ("scale=%d:%d:force_original_aspect_ratio=decrease,pad=%d:%d:(ow-iw)/2:(oh-ih)/2,setsar=1,fps=24"
          % (width, height, width, height))
    cmd = ["ffmpeg", "-y", "-loglevel", "error", "-i", str(src)]
    if not info["has_audio"]:
        cmd += ["-f", "lavfi", "-i", "anullsrc=channel_layout=stereo:sample_rate=44100"]
    cmd += ["-vf", vf, "-c:v", "libx264", "-preset", "veryfast", "-crf", "20", "-pix_fmt", "yuv420p",
            "-c:a", "aac", "-ar", "44100", "-ac", "2", "-b:a", "128k"]
    if not info["has_audio"]:
        cmd += ["-map", "0:v:0", "-map", "1:a:0", "-shortest"]
    cmd.append(str(dst))
    subprocess.run(cmd, capture_output=True, timeout=600, check=True)


def _merge_sync(names: list, out_name: str) -> None:
    sources = [path_of(n) for n in names]
    first = probe(sources[0])
    width, height = first["width"] or 1280, first["height"] or 720
    work = config.FILES / ("merge_" + uuid.uuid4().hex[:8])
    work.mkdir()
    try:
        parts = []
        for i, src in enumerate(sources):
            part = work / ("%02d.mp4" % i)
            _normalize(src, part, width, height)
            parts.append(part)
        listing = work / "list.txt"
        listing.write_text("".join("file '%s'\n" % p.name for p in parts), encoding="utf-8")
        # 合成的成片同样写入 AI 生成隐式标识（各分镜画面里已带显式水印）
        subprocess.run(
            ["ffmpeg", "-y", "-loglevel", "error", "-f", "concat", "-safe", "0", "-i", str(listing),
             "-c", "copy", *aigc_label_args(Path(out_name).stem), str(path_of(out_name))],
            capture_output=True, timeout=600, check=True,
        )
    finally:
        shutil.rmtree(work, ignore_errors=True)


async def merge(names: list, out_name: str) -> None:
    try:
        await asyncio.to_thread(_merge_sync, names, out_name)
    except subprocess.CalledProcessError as e:
        raise MediaError("合成失败：%s" % ((e.stderr or b"").decode("utf-8", "replace")[-300:] or e))
