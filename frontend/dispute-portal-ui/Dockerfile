# ==========================================
# Stage 1: Build Angular SPA
# ==========================================
FROM node:22-alpine AS builder
WORKDIR /app

COPY package.json package-lock.json* ./
RUN npm ci

COPY . .
RUN npm run build -- --configuration production

# ==========================================
# Stage 2: Serve with Nginx
# ==========================================
FROM nginx:1.27-alpine

# Remove default Nginx static files & config
RUN rm -rf /usr/share/nginx/html/* /etc/nginx/conf.d/default.conf

# Copy custom Nginx SPA + API reverse-proxy config
COPY nginx.conf /etc/nginx/conf.d/default.conf

# Copy built Angular browser bundle
COPY --from=builder /app/dist/dispute-portal-ui/browser /usr/share/nginx/html

EXPOSE 80

HEALTHCHECK --interval=15s --timeout=5s --start-period=10s --retries=3 \
  CMD wget -qO- http://localhost:80/ || exit 1

CMD ["nginx", "-g", "daemon off;"]
