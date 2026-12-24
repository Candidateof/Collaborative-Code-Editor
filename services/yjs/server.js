const { WebSocketServer } = require('ws');
const { setupWSConnection } = require('y-websocket/bin/utils');

const port = parseInt(process.env.PORT || '1234', 10);
const wss = new WebSocketServer({ port });

wss.on('connection', (ws, req) => {
  setupWSConnection(ws, req);
  console.log(`connection: ${req.url}`);
});

console.log(`Yjs server listening on :${port}`);
