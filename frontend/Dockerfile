# Base de la imagen final (debe ir antes del primer FROM)
ARG BASE=nginx:1.27-alpine

# Tienda y panel compilados, servidos por nginx (Parte 6).
# nginx también reenvía /api al API Gateway, así navegador y API quedan en el mismo dominio.
FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
# Cypress (pruebas de punta a punta) baja un programa de ~250 MB que la tienda no necesita para compilarse:
# aquí no se descarga, así la construcción es más rápida y no falla con una conexión lenta.
ENV CYPRESS_INSTALL_BINARY=0
RUN --mount=type=cache,target=/root/.npm npm ci --no-audit --no-fund
COPY . .
RUN npm run build

# Docker Compose: nginx normal en el puerto 80.
# Kubernetes (sin root): docker build --build-arg BASE=nginxinc/nginx-unprivileged:1.27-alpine --build-arg PUERTO=8080 .
FROM ${BASE}
ARG PUERTO=80
ENV NGINX_PUERTO=${PUERTO} \
    NGINX_RESOLVER=127.0.0.11 \
    GATEWAY_URL=http://api-gateway:8080
# La imagen de nginx convierte las plantillas de /etc/nginx/templates en /etc/nginx/conf.d al arrancar
COPY nginx.conf /etc/nginx/templates/default.conf.template
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE ${PUERTO}
HEALTHCHECK --interval=30s --timeout=5s --retries=3 CMD wget -q -O /dev/null http://127.0.0.1:${NGINX_PUERTO}/salud || exit 1
