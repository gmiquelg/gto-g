# Development image: dependencies are installed at build time; the source is bind-mounted by Compose.
FROM node:26-alpine AS dependencies

WORKDIR /app

COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund

FROM dependencies AS development

COPY . .

EXPOSE 8000

CMD ["npm", "run", "dev"]
