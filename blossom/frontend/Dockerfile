# ---------- Compilacion ----------
FROM node:22-alpine AS build
WORKDIR /build

# npm ci necesita el lockfile y respeta las versiones exactas que se probaron.
COPY package.json package-lock.json ./
RUN npm ci

COPY . .
# Vacio a proposito: nginx sirve el backend bajo el mismo origen, de modo que las
# peticiones salen relativas (/api/...) y la imagen no queda atada a una URL.
ENV VITE_API_URL=""
RUN npm run build

# ---------- Ejecucion ----------
FROM nginx:1.27-alpine AS runtime

COPY --from=build /build/dist /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf

EXPOSE 80
