# syntax=docker/dockerfile:1

# ===== Stage 1: build de producao do Angular =====
FROM node:22-alpine AS build
WORKDIR /app

# Camada de dependencias cacheada enquanto package*.json nao mudar
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund

COPY . .
RUN npm run build -- --configuration production

# ===== Stage 2: Nginx servindo a SPA + proxy reverso para a API =====
FROM nginx:1.27-alpine

COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/event-manager-ui/browser /usr/share/nginx/html

EXPOSE 80

HEALTHCHECK --interval=10s --timeout=3s --retries=3 \
  CMD wget -qO- http://127.0.0.1/ > /dev/null || exit 1

CMD ["nginx", "-g", "daemon off;"]
