FROM node:24-bookworm-slim AS build
WORKDIR /workspace

COPY package.json package-lock.json ./
RUN npm ci

COPY index.html env.d.ts vite.config.ts tsconfig*.json ./
COPY public/ public/
COPY src/ src/
RUN npm run build-only

FROM nginx/nginx-unprivileged:stable-alpine-slim
ENV BLUEGAUGE_BACKEND_ADDRESS=backend:8080 \
    NGINX_ENTRYPOINT_LOCAL_RESOLVERS=1 \
    NGINX_ENVSUBST_FILTER="^(BLUEGAUGE_BACKEND_ADDRESS|NGINX_LOCAL_RESOLVERS)$"

COPY nginx.conf.template /etc/nginx/templates/default.conf.template
COPY --from=build /workspace/dist/ /app/

EXPOSE 8080
