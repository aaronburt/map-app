import base64
import hashlib
import json
import struct
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

NOW = time.time()


def entity(state, latitude, longitude, minutes_ago, name=None):
    attributes = {"latitude": latitude, "longitude": longitude}
    if name:
        attributes["friendly_name"] = name
    return {"s": state, "a": attributes, "lu": NOW - minutes_ago * 60}


ENTITIES = {
    "zone.home": entity("0", 51.50809, -0.12806, 0),
    "person.june": entity("home", 51.50809, -0.12806, 34),
    "person.maya": entity("not_home", 51.51942, -0.12695, 2, "Maya"),
    "person.theo": entity("not_home", 51.50070, -0.12462, 11, "Theo"),
}
ENTITIES["person.june"]["a"]["friendly_name"] = "June"


class Handler(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"

    def reply(self, body):
        data = json.dumps(body).encode()
        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def do_POST(self):
        self.rfile.read(int(self.headers.get("Content-Length", 0)))
        self.reply({"access_token": "screenshots", "expires_in": 1800})

    def do_GET(self):
        if self.path != "/api/websocket":
            self.reply({"providers": []})
            return
        key = self.headers["Sec-WebSocket-Key"] + "258EAFA5-E914-47DA-95CA-C5AB0DC85B11"
        self.send_response(101)
        self.send_header("Upgrade", "websocket")
        self.send_header("Connection", "Upgrade")
        self.send_header("Sec-WebSocket-Accept", base64.b64encode(hashlib.sha1(key.encode()).digest()).decode())
        self.end_headers()
        self.close_connection = True
        self.send({"type": "auth_required"})
        while (message := self.receive()) is not None:
            kind = message.get("type")
            if kind == "auth":
                self.send({"type": "auth_ok"})
            elif kind == "get_states":
                self.send({"id": message["id"], "type": "result", "success": True,
                           "result": [{"entity_id": name} for name in ENTITIES]})
            elif kind == "subscribe_entities":
                self.send({"id": message["id"], "type": "result", "success": True, "result": None})
                self.send({"id": message["id"], "type": "event", "event": {"a": ENTITIES}})

    def frame(self, opcode, data):
        size = len(data)
        length = bytes([size]) if size < 126 else bytes([126]) + struct.pack(">H", size)
        self.wfile.write(bytes([0x80 | opcode]) + length + data)
        self.wfile.flush()

    def send(self, body):
        self.frame(1, json.dumps(body).encode())

    def receive(self):
        while True:
            head = self.rfile.read(2)
            if len(head) < 2:
                return None
            opcode, size = head[0] & 0x0F, head[1] & 0x7F
            if size == 126:
                size = struct.unpack(">H", self.rfile.read(2))[0]
            elif size == 127:
                size = struct.unpack(">Q", self.rfile.read(8))[0]
            mask = self.rfile.read(4)
            data = bytes(byte ^ mask[i % 4] for i, byte in enumerate(self.rfile.read(size)))
            if opcode == 8:
                return None
            if opcode == 9:
                self.frame(10, data)
            elif opcode == 1:
                return json.loads(data)


if __name__ == "__main__":
    ThreadingHTTPServer(("0.0.0.0", 8123), Handler).serve_forever()
