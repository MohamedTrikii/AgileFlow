# syntax=docker/dockerfile:1

# ---- Build ----
FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY . .
RUN npm run build

# ---- Serve ----
# nginx serves the Angular build and proxies /api to the backend (API_URL), so the browser
# talks to a single origin: no CORS, and the API address is never baked into the bundle.
# The unprivileged image runs nginx as the "nginx" user (uid 101), so it listens on 8080, not 80.
FROM nginxinc/nginx-unprivileged:1.27-alpine
COPY nginx/default.conf.template /etc/nginx/templates/default.conf.template
COPY --from=build /app/dist/agileflow/browser /usr/share/nginx/html
ENV API_URL=http://backend:8080
EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=3s --retries=5 CMD wget -qO- http://127.0.0.1:8080/ >/dev/null || exit 1
