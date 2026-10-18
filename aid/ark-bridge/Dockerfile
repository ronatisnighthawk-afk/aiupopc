# 火山方舟兼容层：AID 的模型调用经这里转发到 Token 超市（new-api）
FROM python:3.12-slim
ARG PIP_INDEX_URL=http://mirrors.cloud.aliyuncs.com/pypi/simple/
ARG PIP_TRUSTED_HOST=mirrors.cloud.aliyuncs.com
WORKDIR /app
RUN pip install --no-cache-dir "fastapi>=0.115" "uvicorn>=0.30" "httpx>=0.27"
COPY app.py ./
ENV PYTHONUNBUFFERED=1 TZ=Asia/Shanghai
EXPOSE 8080
CMD ["uvicorn", "app:app", "--host", "0.0.0.0", "--port", "8080"]
