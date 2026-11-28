# ---------- Etapa 1: compilación de Angular (Node) ----------
FROM node:22-alpine AS build
WORKDIR /app

# Dependencias en su propia capa (se reutiliza mientras no cambie package-lock.json)
COPY package.json package-lock.json ./
RUN npm ci

COPY . .
RUN npm run build

# ---------- Etapa 2: servidor web (nginx, sin Node ni node_modules) ----------
FROM nginx:1.29-alpine

# La imagen oficial de nginx procesa /etc/nginx/templates/*.template con envsubst al arrancar:
#   PORT        puerto en el que escucha (Render lo define; en compose es 80)
#   BACKEND_URL a dónde se reenvía /api (http://backend:8080 en compose, URL https en la nube)
ENV PORT=80 \
    BACKEND_URL=http://backend:8080
COPY nginx.conf.template /etc/nginx/templates/default.conf.template
COPY --from=build /app/dist/bibliotech-v2fe/browser/ /usr/share/nginx/html/

EXPOSE 80
