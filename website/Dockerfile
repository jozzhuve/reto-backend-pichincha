# syntax=docker/dockerfile:1
FROM node:22-bookworm-slim AS docs-build
WORKDIR /workspace/website

COPY website/package*.json ./
# Cuando exista un lock versionado, npm ci será obligatorio para reproducir las dependencias.
RUN if [ -f package-lock.json ]; then npm ci; else npm install; fi

COPY website/ ./
COPY docs/ /workspace/docs/
ARG DOCUSAURUS_URL=http://localhost:3000
RUN DOCUSAURUS_URL="$DOCUSAURUS_URL" npm run build

FROM nginx/nginx-unprivileged:stable-alpine AS docs-runtime
COPY website/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=docs-build /workspace/website/build/ /usr/share/nginx/html/
EXPOSE 8080

# Heroku asigna el puerto HTTP y el usuario de ejecución de forma dinámica.
FROM docs-runtime AS heroku
COPY website/heroku-nginx.conf /etc/nginx/heroku.conf
COPY website/scripts/start-heroku.sh /usr/local/bin/start-heroku.sh
ENTRYPOINT ["/bin/sh", "/usr/local/bin/start-heroku.sh"]

# Mantiene como imagen predeterminada la variante local ya usada por Compose.
FROM docs-runtime AS local
