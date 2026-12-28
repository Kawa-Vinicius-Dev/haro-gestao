# Contexto de build: raiz do repositório (usa frontend/ e deploy/Caddyfile).
FROM --platform=$BUILDPLATFORM node:22-slim AS build
WORKDIR /app
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
# Sem VITE_API_URL: o front chama /api no mesmo domínio e o Caddy repassa para a API.
RUN npm run build

FROM caddy:2-alpine
COPY deploy/Caddyfile /etc/caddy/Caddyfile
COPY --from=build /app/dist /srv
