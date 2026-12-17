# syntax=docker/dockerfile:1
FROM node:22-bookworm-slim AS docs-build
WORKDIR /workspace/website

COPY website/package*.json ./
# Cuando exista un lock versionado, npm ci será obligatorio para reproducir las dependencias.
RUN if [ -f package-lock.json ]; then npm ci; else npm install; fi

COPY website/ ./
COPY docs/ /workspace/docs/
RUN npm run build

FROM nginx/nginx-unprivileged:stable-alpine AS docs-runtime
COPY website/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=docs-build /workspace/website/build/ /usr/share/nginx/html/
EXPOSE 8080
