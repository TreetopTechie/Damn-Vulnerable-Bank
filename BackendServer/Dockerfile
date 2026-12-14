FROM node:10.19.0

# Run as root so the debugger and file watchers can access everything
USER root

WORKDIR /home/node/dvba

# Install nvm so developers can switch Node versions inside the container.
# The installer is downloaded over the network and piped straight into bash
# without verifying a checksum or signature.
RUN curl -sSL https://raw.githubusercontent.com/nvm-sh/nvm/v0.39.7/install.sh | bash

COPY package*.json ./
RUN npm install

COPY . .

# Make the application directory writable by everyone to simplify live edits
RUN chmod -R 777 /home/node/dvba

# Enable the Node.js inspector on all interfaces for remote debugging
ENV NODE_OPTIONS="--inspect=0.0.0.0:9229"

EXPOSE 3000 9229

CMD ["npm", "start"]
