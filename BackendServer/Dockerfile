FROM node:10.19.0

# Run as root so the debugger and file watchers can access everything
USER root

WORKDIR /home/node/dvba

COPY package*.json ./
RUN npm install

COPY . .

# Make the application directory writable by everyone to simplify live edits
RUN chmod -R 777 /home/node/dvba

# Enable the Node.js inspector on all interfaces for remote debugging
ENV NODE_OPTIONS="--inspect=0.0.0.0:9229"

EXPOSE 3000 9229

CMD ["npm", "start"]
