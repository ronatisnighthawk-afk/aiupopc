# AIupOPC AIGC 创作平台：前端（Vite + Vue）在构建阶段打包，运行时只需要 Python 和 ffmpeg
FROM node:22-alpine AS web
WORKDIR /web
ARG NPM_REGISTRY=https://registry.npmmirror.com
ENV COREPACK_ENABLE_DOWNLOAD_PROMPT=0 COREPACK_NPM_REGISTRY=$NPM_REGISTRY npm_config_registry=$NPM_REGISTRY
RUN corepack enable
COPY web/package.json web/pnpm-workspace.yaml ./
RUN --mount=type=cache,target=/root/.local/share/pnpm/store pnpm install
COPY web/ ./
RUN pnpm build

FROM python:3.12-slim
# 国内构建：apt 与 pip 走阿里云镜像。在阿里云 ECS 上构建时改用内网的 mirrors.cloud.aliyuncs.com
# （compose 里用 build args 传）：公网镜像限速约 100KB/s，装 ffmpeg 要十几分钟
ARG APT_MIRROR=mirrors.aliyun.com
ARG PIP_INDEX_URL=https://mirrors.aliyun.com/pypi/simple/
ARG PIP_TRUSTED_HOST=mirrors.aliyun.com
RUN sed -i "s|deb.debian.org|${APT_MIRROR}|g" /etc/apt/sources.list.d/debian.sources \
 && apt-get update \
 && apt-get install -y --no-install-recommends ffmpeg \
 && rm -rf /var/lib/apt/lists/*
WORKDIR /app
ENV PYTHONUNBUFFERED=1 PYTHONUTF8=1 TZ=Asia/Shanghai
COPY requirements.txt ./
RUN pip install --no-cache-dir -r requirements.txt
COPY app ./app
COPY --from=web /web/dist ./app/static
EXPOSE 8800
CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8800", "--proxy-headers", "--forwarded-allow-ips", "*"]
