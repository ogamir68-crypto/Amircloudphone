FROM node:20-alpine
RUN apk add --no-cache docker-cli android-tools
WORKDIR /app
COPY package.json ./
RUN npm install --omit=dev
COPY server.js hash-password.js ./
EXPOSE 8787
CMD ["node", "server.js"]
