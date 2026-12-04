FROM node:24-alpine

WORKDIR /app

COPY package*.json ./
RUN CYPRESS_INSTALL_BINARY=0 npm install

COPY . .

EXPOSE 4200

CMD ["npm", "run", "start", "--", "--host", "0.0.0.0"]
