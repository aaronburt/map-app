import base64
import hashlib
import json
import struct
import time
import zlib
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


def png(back, front):
    def chunk(kind, data):
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))

    rows = b"".join(
        b"\0" + b"".join(bytes(front if (x - 256) ** 2 + (y - 200) ** 2 < 110 ** 2 or y > 360 else back) for x in range(512))
        for y in range(512)
    )
    header = struct.pack(">IIBBBBB", 512, 512, 8, 2, 0, 0, 0)
    return b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", header) + chunk(b"IDAT", zlib.compress(rows)) + chunk(b"IEND", b"")


PICTURES = {"maya": png((40, 120, 90), (240, 200, 160)), "theo": png((200, 90, 40), (250, 230, 120))}
for name, picture in PICTURES.items():
    ENTITIES[f"person.{name}"]["a"]["entity_picture"] = f"/api/image/serve/{name}/512x512"


ENTITIES["person.maya"]["a"].update(source="device_tracker.maya", gps_accuracy=12)
ENTITIES["device_tracker.maya"] = {"s": "not_home", "a": {"speed": 1.4, "course": 45, "altitude": 38}, "lu": NOW}
REGISTRY = [{"entity_id": "device_tracker.maya", "device_id": "maya", "unique_id": "w_tracker"}]
for key, value in {"battery_level": "82", "battery_state": "charging", "activity": "walking",
                   "geocoded_location": "14 Station Road, Northside"}.items():
    ENTITIES[f"sensor.maya_{key}"] = {"s": value, "a": {}, "lu": NOW}
    REGISTRY.append({"entity_id": f"sensor.maya_{key}", "device_id": "maya", "unique_id": f"w_{key}"})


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
        if self.path.startswith("/api/image/serve/"):
            data = PICTURES[self.path.split("/")[4]]
            self.send_response(200)
            self.send_header("Content-Type", "image/png")
            self.send_header("Content-Length", str(len(data)))
            self.end_headers()
            self.wfile.write(data)
            return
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
                           "result": [{"entity_id": name, "attributes": data["a"]} for name, data in ENTITIES.items()]})
            elif kind == "config/entity_registry/list":
                self.send({"id": message["id"], "type": "result", "success": True, "result": REGISTRY})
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
