# Builds plus-ui inside Docker, so no local Node or pnpm is needed.
FROM node:22-alpine AS build
WORKDIR /src
ARG NPM_REGISTRY=https://registry.npmmirror.com
ENV COREPACK_ENABLE_DOWNLOAD_PROMPT=0 NODE_OPTIONS=--max-old-space-size=4096     COREPACK_NPM_REGISTRY=$NPM_REGISTRY npm_config_registry=$NPM_REGISTRY
RUN corepack enable
COPY package.json pnpm-lock.yaml pnpm-workspace.yaml ./
# Upstream pnpm-lock.yaml lags behind package.json, so a frozen install fails.
RUN --mount=type=cache,target=/root/.local/share/pnpm/store pnpm install --no-frozen-lockfile
COPY . .
RUN pnpm build:prod

FROM nginx:latest
COPY --from=build /src/dist /usr/share/nginx/html
