# AI 平台前台（ai.aiupopc.cn）：与园区版门户共用 portal-web 源码，用 vite.platform.config.ts 构建。
# 服务器上放在 /opt/aiupopc-platform/ruoyi/platform.Dockerfile，compose 的 platform-portal 服务使用。
FROM node:22-alpine AS build
WORKDIR /src
ARG NPM_REGISTRY=https://registry.npmmirror.com
ENV COREPACK_ENABLE_DOWNLOAD_PROMPT=0 NODE_OPTIONS=--max-old-space-size=4096 \
    COREPACK_NPM_REGISTRY=$NPM_REGISTRY npm_config_registry=$NPM_REGISTRY
RUN corepack enable
COPY package.json pnpm-workspace.yaml ./
RUN --mount=type=cache,target=/root/.local/share/pnpm/store pnpm install
COPY . .
RUN pnpm build:platform && mv dist-platform/platform.html dist-platform/index.html

FROM nginx:latest
COPY --from=build /src/dist-platform /usr/share/nginx/html
