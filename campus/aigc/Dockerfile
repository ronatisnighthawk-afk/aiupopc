# AIGC 创作台（校园版）：FastAPI + 原生前端，通过 new-api 调用视频模型。
# 数据（SQLite、上传图、生成的视频）都在 /app/data，由 compose 挂成数据卷。
FROM python:3.12-slim

WORKDIR /app
ENV PIP_INDEX_URL=https://mirrors.aliyun.com/pypi/simple/ \
    PIP_TRUSTED_HOST=mirrors.aliyun.com \
    PYTHONUNBUFFERED=1 \
    PYTHONUTF8=1 \
    TZ=Asia/Shanghai

COPY requirements.txt ./
RUN pip install --no-cache-dir -r requirements.txt

COPY app ./app

EXPOSE 8800
CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8800"]
