import asyncio
import json
import threading
import time
from collections import deque
from functools import partial
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
import websockets

CLIENTS = {}  # {websocket: {"id": str, "name": str, "ip": str, "deviceType": str, "msgs": deque}}
RATE_LIMIT_MAX = 30
RATE_LIMIT_WINDOW = 5.0
MAX_NAME_LEN = 32

def start_http_server():
    handler = partial(SimpleHTTPRequestHandler, directory=".")
    httpd = ThreadingHTTPServer(("0.0.0.0", 8080), handler)
    print("[HTTP] Web UI berjalan di http://0.0.0.0:8080")
    httpd.serve_forever()

async def broadcast(payload, exclude=None):
    msg = json.dumps(payload)
    targets = [ws for ws in CLIENTS if ws != exclude]
    if targets:
        await asyncio.gather(*[ws.send(msg) for ws in targets], return_exceptions=True)

async def broadcast_peers():
    peers = [
        {
            "id": info["id"],
            "name": info["name"],
            "ip": info["ip"],
            "deviceType": info.get("deviceType", "laptop"),
        }
        for info in CLIENTS.values()
    ]
    await broadcast({"type": "PEERS", "peers": peers})

def is_rate_limited(info):
    now = time.monotonic()
    q = info["msgs"]
    while q and now - q[0] > RATE_LIMIT_WINDOW:
        q.popleft()
    if len(q) >= RATE_LIMIT_MAX:
        return True
    q.append(now)
    return False

async def ws_handler(websocket):
    client_ip = websocket.remote_address[0]
    client_id = str(id(websocket))
    try:
        async for raw in websocket:
            try:
                data = json.loads(raw)
                if not isinstance(data, dict) or "type" not in data:
                    continue
            except (json.JSONDecodeError, TypeError):
                continue

            msg_type = data.get("type")

            if msg_type == "JOIN":
                name = str(data.get("name", "")).strip()[:MAX_NAME_LEN] or "Node"
                device_type = data.get("deviceType", "laptop")
                if device_type not in ("laptop", "hp"):
                    device_type = "laptop"

                CLIENTS[websocket] = {
                    "id": client_id,
                    "name": name,
                    "ip": client_ip,
                    "deviceType": device_type,
                    "msgs": deque(),
                }
                await websocket.send(json.dumps({"type": "WELCOME", "id": client_id}))
                await broadcast({"type": "SYSTEM", "text": f"{name} bergabung ke signaling."}, exclude=websocket)
                await broadcast_peers()

                # Instruksikan klien baru untuk memulai koneksi P2P (Offer) ke peer yang sudah ada
                existing_peers = [info["id"] for ws, info in CLIENTS.items() if ws != websocket]
                if existing_peers:
                    await websocket.send(json.dumps({"type": "INITIATE_P2P", "targets": existing_peers}))

            elif msg_type == "SIGNAL":
                sender_info = CLIENTS.get(websocket)
                if not sender_info or is_rate_limited(sender_info):
                    continue
                target_id = data.get("target")
                for ws, info in CLIENTS.items():
                    if info["id"] == target_id:
                        await ws.send(json.dumps({
                            "type": "SIGNAL",
                            "sender": client_id,
                            "senderName": sender_info.get("name", "Peer"),
                            "senderIp": client_ip,
                            "signal": data["signal"]
                        }))
                        break

    except websockets.ConnectionClosed:
        pass
    finally:
        if websocket in CLIENTS:
            left_name = CLIENTS.pop(websocket)["name"]
            await broadcast({"type": "SYSTEM", "text": f"{left_name} keluar dari signaling."})
            await broadcast_peers()

async def main():
    threading.Thread(target=start_http_server, daemon=True).start()
    async with websockets.serve(ws_handler, "0.0.0.0", 8765):
        print("[WS] WebRTC Signaling Server aktif di port 8765")
        await asyncio.Future()

if __name__ == "__main__":
    asyncio.run(main())
