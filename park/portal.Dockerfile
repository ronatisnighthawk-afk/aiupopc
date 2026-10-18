# Builds the public portal (portal-web) inside Docker, so no local Node or pnpm is needed.
FROM node:22-alpine AS build
WORKDIR /src
ARG NPM_REGISTRY=https://registry.npmmirror.com
ENV COREPACK_ENABLE_DOWNLOAD_PROMPT=0 NODE_OPTIONS=--max-old-space-size=4096     COREPACK_NPM_REGISTRY=$NPM_REGISTRY npm_config_registry=$NPM_REGISTRY
RUN corepack enable
COPY package.json pnpm-workspace.yaml ./
RUN --mount=type=cache,target=/root/.local/share/pnpm/store pnpm install
COPY . .
RUN pnpm build

FROM nginx:latest
COPY --from=build /src/dist /usr/share/nginx/html
