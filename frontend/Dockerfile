# syntax=docker/dockerfile:1
# Frontend Next.js en modo standalone: la imagen final trae solo lo necesario para correr.

FROM node:24-slim AS deps
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci

FROM node:24-slim AS build
WORKDIR /app
# Next fija los rewrites (/api -> backend) al compilar, por eso API_URL es argumento de build.
ARG API_URL=http://backend:8080
ENV API_URL=$API_URL \
    NEXT_TELEMETRY_DISABLED=1
COPY --from=deps /app/node_modules node_modules
COPY . .
RUN npm run build

FROM node:24-slim
WORKDIR /app
ARG API_URL=http://backend:8080
ENV NODE_ENV=production \
    NEXT_TELEMETRY_DISABLED=1 \
    API_URL=$API_URL \
    HOSTNAME=0.0.0.0 \
    PORT=3000
COPY --from=build --chown=node /app/.next/standalone ./
COPY --from=build --chown=node /app/.next/static .next/static
COPY --from=build --chown=node /app/public public
USER node
EXPOSE 3000
HEALTHCHECK --interval=15s --timeout=3s --start-period=20s --retries=5 \
    CMD node -e "fetch('http://127.0.0.1:3000/login').then(r=>process.exit(r.status<500?0:1)).catch(()=>process.exit(1))"
CMD ["node", "server.js"]
