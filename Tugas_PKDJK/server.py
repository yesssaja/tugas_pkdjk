import asyncio
import json
import secrets
import string
import threading
import time
from collections import deque
from functools import partial
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
import websockets

USERS = {}  # {ws: {"id", "name", "ip", "deviceType", "pubKey", "roomId", "msgs"}}
ROOMS = {}  # {roomId: {"id", "name", "type", "adminId", "adminName", "joinCode", "members": set(ws), "participants": set(id), "history": deque}}

RATE_LIMIT_MAX = 20
RATE_LIMIT_WINDOW = 5.0
MAX_NAME_LEN = 32
MAX_TEXT_LEN = 4096
MAX_HISTORY = 50


def start_http_server():
    handler = partial(SimpleHTTPRequestHandler, directory=".")
    httpd = ThreadingHTTPServer(("0.0.0.0", 8080), handler)
    print("[HTTP] Web UI berjalan di http://0.0.0.0:8080")
    httpd.serve_forever()


def generate_join_code(length=6):
    alphabet = string.ascii_uppercase + string.digits
    return "".join(secrets.choice(alphabet) for _ in range(length))


def is_rate_limited(info):
    now = time.monotonic()
    q = info["msgs"]
    while q and now - q[0] > RATE_LIMIT_WINDOW:
        q.popleft()
    if len(q) >= RATE_LIMIT_MAX:
        return True
    q.append(now)
    return False


async def send_safe(ws, payload):
    try:
        await ws.send(json.dumps(payload))
    except Exception:
        pass


def is_user_online(user_id):
    return any(u["id"] == user_id for u in USERS.values())


async def broadcast_lobby():
    online_users = [
        {
            "id": u["id"],
            "name": u["name"],
            "ip": u["ip"],
            "deviceType": u["deviceType"],
            "pubKey": u["pubKey"],
        }
        for u in USERS.values()
    ]

    async def send_to_user(ws, u):
        groups = [
            {
                "id": r["id"],
                "name": r["name"],
                "adminId": r["adminId"],
                "adminName": r["adminName"],
                "memberCount": len(r["members"]),
                "isAdmin": r["adminId"] == u["id"] or (bool(u.get("deviceId")) and r.get("adminDeviceId") == u.get("deviceId")),
                "joinCode": r["joinCode"] if (r["adminId"] == u["id"] or (bool(u.get("deviceId")) and r.get("adminDeviceId") == u.get("deviceId"))) else "",
            }
            for r in ROOMS.values()
            if r["type"] == "group"
        ]
        await send_safe(ws, {"type": "LOBBY_STATE", "users": online_users, "groups": groups})

    if USERS:
        await asyncio.gather(*[send_to_user(ws, u) for ws, u in list(USERS.items())], return_exceptions=True)


async def broadcast_room_peers(room_id):
    room = ROOMS.get(room_id)
    if not room:
        return
    peers = [
        {
            "id": USERS[ws]["id"],
            "name": USERS[ws]["name"],
            "ip": USERS[ws]["ip"],
            "deviceType": USERS[ws]["deviceType"],
            "pubKey": USERS[ws]["pubKey"],
        }
        for ws in list(room["members"])
        if ws in USERS
    ]
    payload = {"type": "ROOM_PEERS", "roomId": room_id, "peers": peers}
    await asyncio.gather(*[send_safe(ws, payload) for ws in list(room["members"])], return_exceptions=True)


async def broadcast_room_system(room_id, text):
    room = ROOMS.get(room_id)
    if not room:
        return
    payload = {"type": "SYSTEM", "roomId": room_id, "text": text}
    room["history"].append(payload)
    await asyncio.gather(*[send_safe(ws, payload) for ws in list(room["members"])], return_exceptions=True)


async def leave_current_room(ws):
    user = USERS.get(ws)
    if not user or not user["roomId"]:
        return
    room_id = user["roomId"]
    user["roomId"] = None
    room = ROOMS.get(room_id)
    if not room:
        return
    room["members"].discard(ws)
    if not room["members"]:
        # Room pribadi dihapus jika kosong; grup tetap ada selama admin masih online
        if room["type"] == "private" or not is_user_online(room["adminId"]):
            ROOMS.pop(room_id, None)
    else:
        await broadcast_room_system(room_id, f"{user['name']} keluar dari room.")
        await broadcast_room_peers(room_id)
    await broadcast_lobby()


async def enter_room(ws, room):
    user = USERS[ws]
    await leave_current_room(ws)
    user["roomId"] = room["id"]
    room["members"].add(ws)

    is_admin = room["type"] == "group" and room["adminId"] == user["id"]
    display_name = room["name"]
    other_participant_id = ""
    if room["type"] == "private":
        for pid in room.get("participants", set()):
            if pid != user["id"]:
                other_participant_id = pid
                other_u = next((u for u in USERS.values() if u["id"] == pid), None)
                if other_u:
                    display_name = other_u["name"]

    await send_safe(ws, {
        "type": "ROOM_JOINED",
        "room": {
            "id": room["id"],
            "name": display_name,
            "type": room["type"],
            "isAdmin": is_admin,
            "joinCode": room["joinCode"] if is_admin else "",
            "adminName": room.get("adminName", ""),
            "otherId": other_participant_id,
        },
    })

    # Replay riwayat pesan room agar pesan yang dikirim sebelum lawan masuk tetap terbaca
    for item in list(room["history"]):
        if item["type"] == "SYSTEM":
            await send_safe(ws, item)
        elif item["type"] == "CHAT_RECORD":
            if item["senderId"] == user["id"]:
                env = item["envelopes"].get(user["id"])
                if env:
                    await send_safe(ws, {
                        "type": "CHAT",
                        "roomId": room["id"],
                        "senderId": item["senderId"],
                        "sender": item["sender"],
                        "ip": item["ip"],
                        "deviceType": item["deviceType"],
                        "encrypted": True,
                        "isSelf": True,
                        "text": env["ct"],
                        "nonce": env["nonce"],
                        "mac": env["mac"],
                    })
            else:
                env = item["envelopes"].get(user["id"])
                if env:
                    await send_safe(ws, {
                        "type": "CHAT",
                        "roomId": room["id"],
                        "senderId": item["senderId"],
                        "sender": item["sender"],
                        "ip": item["ip"],
                        "deviceType": item["deviceType"],
                        "encrypted": True,
                        "isSelf": False,
                        "text": env["ct"],
                        "nonce": env["nonce"],
                        "mac": env["mac"],
                    })

    await broadcast_room_system(room["id"], f"{user['name']} masuk ke room.")
    await broadcast_room_peers(room["id"])
    await broadcast_lobby()


def get_or_create_private_room(user, target_user):
    pair = sorted([user["id"], target_user["id"]])
    room_id = f"pm:{pair[0]}:{pair[1]}"
    if room_id not in ROOMS:
        ROOMS[room_id] = {
            "id": room_id,
            "name": f"{user['name']} & {target_user['name']}",
            "type": "private",
            "adminId": "",
            "adminName": "",
            "joinCode": "",
            "members": set(),
            "participants": set(pair),
            "history": deque(maxlen=MAX_HISTORY),
        }
    return ROOMS[room_id]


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
                pub_key = str(data.get("pubKey", ""))[:1024]
                device_id = str(data.get("deviceId", ""))[:64]

                USERS[websocket] = {
                    "id": client_id,
                    "deviceId": device_id,
                    "name": name,
                    "ip": client_ip,
                    "deviceType": device_type,
                    "pubKey": pub_key,
                    "roomId": None,
                    "msgs": deque(),
                }
                # Pulihkan kepemilikan grup jika admin reconnect dengan deviceId yang sama
                if device_id:
                    for r in ROOMS.values():
                        if r["type"] == "group" and r.get("adminDeviceId") == device_id:
                            r["adminId"] = client_id
                            r["adminName"] = name
                await send_safe(websocket, {
                    "type": "WELCOME",
                    "id": client_id,
                    "name": name,
                    "ip": client_ip,
                })
                await broadcast_lobby()

            elif msg_type == "OPEN_PRIVATE":
                user = USERS.get(websocket)
                target_id = str(data.get("targetId", ""))
                if not user or not target_id or target_id == user["id"]:
                    continue

                target_ws = next((w for w, u in USERS.items() if u["id"] == target_id), None)
                if not target_ws:
                    await send_safe(websocket, {"type": "ERROR", "text": "Perangkat tujuan sedang offline."})
                    continue

                target_user = USERS[target_ws]
                room = get_or_create_private_room(user, target_user)
                await enter_room(websocket, room)
                if target_user["roomId"] != room["id"]:
                    await send_safe(target_ws, {
                        "type": "NOTIFICATION",
                        "kind": "private_invite",
                        "fromId": user["id"],
                        "fromName": user["name"],
                        "roomId": room["id"],
                        "text": f"{user['name']} membuka chat pribadi dengan Anda.",
                    })

            elif msg_type == "REQUEST_GROUP_CODE":
                user = USERS.get(websocket)
                room_id = str(data.get("roomId", ""))
                group = ROOMS.get(room_id)
                if not user or not group or group["type"] != "group":
                    await send_safe(websocket, {"type": "ERROR", "text": "Grup tidak ditemukan."})
                    continue

                admin_ws = next((w for w, u in USERS.items() if u["id"] == group["adminId"]), None)
                if not admin_ws:
                    await send_safe(websocket, {"type": "ERROR", "text": "Admin grup sedang offline."})
                    continue

                admin_user = USERS[admin_ws]
                pm_room = get_or_create_private_room(user, admin_user)
                await enter_room(websocket, pm_room)
                await broadcast_room_system(pm_room["id"], f"{user['name']} meminta kode join grup '{group['name']}'.")
                await send_safe(admin_ws, {
                    "type": "NOTIFICATION",
                    "kind": "code_request",
                    "fromId": user["id"],
                    "fromName": user["name"],
                    "groupName": group["name"],
                    "roomId": pm_room["id"],
                    "text": f"{user['name']} meminta kode join grup '{group['name']}'.",
                })

            elif msg_type == "CREATE_GROUP":
                user = USERS.get(websocket)
                if not user:
                    continue
                group_name = str(data.get("groupName", "")).strip()[:40]
                if not group_name:
                    await send_safe(websocket, {"type": "ERROR", "text": "Nama grup tidak boleh kosong."})
                    continue

                room_id = "grp:" + secrets.token_hex(4)
                join_code = generate_join_code(6)
                ROOMS[room_id] = {
                    "id": room_id,
                    "name": group_name,
                    "type": "group",
                    "adminId": user["id"],
                    "adminDeviceId": user.get("deviceId", ""),
                    "adminName": user["name"],
                    "joinCode": join_code,
                    "members": set(),
                    "history": deque(maxlen=MAX_HISTORY),
                }
                await enter_room(websocket, ROOMS[room_id])

            elif msg_type == "JOIN_GROUP":
                user = USERS.get(websocket)
                if not user:
                    continue
                room_id = str(data.get("roomId", ""))
                code = str(data.get("joinCode", "")).strip().upper()
                room = ROOMS.get(room_id)
                if not room or room["type"] != "group":
                    await send_safe(websocket, {"type": "ERROR", "text": "Grup tidak ditemukan."})
                    continue
                if user["id"] != room["adminId"] and code != room["joinCode"]:
                    await send_safe(websocket, {"type": "ERROR", "text": "Kode join grup salah! Minta kode dari admin grup."})
                    continue
                await enter_room(websocket, room)

            elif msg_type == "SHARE_GROUP":
                user = USERS.get(websocket)
                room_id = str(data.get("roomId", ""))
                room = ROOMS.get(room_id)
                if not user or not room or room["type"] != "group" or room["adminId"] != user["id"]:
                    continue
                targets = [w for w in list(USERS.keys()) if w != websocket]
                if not targets:
                    await send_safe(websocket, {"type": "SYSTEM", "roomId": room_id, "text": "Belum ada perangkat lain yang online untuk dikirimi undangan."})
                    continue
                notif = {
                    "type": "NOTIFICATION",
                    "kind": "group_share",
                    "fromId": user["id"],
                    "fromName": user["name"],
                    "groupId": room["id"],
                    "groupName": room["name"],
                    "joinCode": room["joinCode"],
                    "text": f"{user['name']} membagikan grup '{room['name']}' (Kode: {room['joinCode']})",
                }
                await asyncio.gather(*[send_safe(w, notif) for w in targets], return_exceptions=True)

            elif msg_type == "LEAVE_ROOM":
                await leave_current_room(websocket)

            elif msg_type == "CHAT":
                user = USERS.get(websocket)
                if not user or not user["roomId"]:
                    continue
                if is_rate_limited(user):
                    await send_safe(websocket, {"type": "ERROR", "text": "Terlalu banyak pesan. Tunggu sebentar."})
                    continue

                room = ROOMS.get(user["roomId"])
                if not room:
                    continue

                envelopes = data.get("envelopes")
                if isinstance(envelopes, dict):
                    clean_envs = {}
                    for tid, env in envelopes.items():
                        if isinstance(env, dict):
                            clean_envs[str(tid)] = {
                                "ct": str(env.get("ct", ""))[:MAX_TEXT_LEN],
                                "nonce": str(env.get("nonce", ""))[:64],
                                "mac": str(env.get("mac", ""))[:64],
                            }

                    room["history"].append({
                        "type": "CHAT_RECORD",
                        "senderId": user["id"],
                        "sender": user["name"],
                        "ip": user["ip"],
                        "deviceType": user["deviceType"],
                        "envelopes": clean_envs,
                    })

                    for member_ws in list(room["members"]):
                        if member_ws in USERS and member_ws != websocket:
                            tid = USERS[member_ws]["id"]
                            if tid in clean_envs:
                                env = clean_envs[tid]
                                await send_safe(member_ws, {
                                    "type": "CHAT",
                                    "roomId": room["id"],
                                    "senderId": user["id"],
                                    "sender": user["name"],
                                    "ip": user["ip"],
                                    "deviceType": user["deviceType"],
                                    "encrypted": True,
                                    "isSelf": False,
                                    "text": env["ct"],
                                    "nonce": env["nonce"],
                                    "mac": env["mac"],
                                })

                    if room["type"] == "private":
                        for pid in room.get("participants", set()):
                            if pid != user["id"]:
                                p_ws = next((w for w, u in USERS.items() if u["id"] == pid), None)
                                if p_ws and USERS[p_ws]["roomId"] != room["id"]:
                                    await send_safe(p_ws, {
                                        "type": "NOTIFICATION",
                                        "kind": "private_msg",
                                        "fromId": user["id"],
                                        "fromName": user["name"],
                                        "roomId": room["id"],
                                        "text": f"Pesan baru dari {user['name']}",
                                    })

    except websockets.ConnectionClosed:
        pass
    finally:
        if websocket in USERS:
            user_id = USERS[websocket]["id"]
            await leave_current_room(websocket)
            USERS.pop(websocket, None)
            if not USERS:
                ROOMS.clear()
            else:
                for rid in list(ROOMS.keys()):
                    r = ROOMS[rid]
                    if r["type"] == "group" and r["adminId"] == user_id and not r["members"]:
                        ROOMS.pop(rid, None)
            await broadcast_lobby()


async def main():
    threading.Thread(target=start_http_server, daemon=True).start()
    async with websockets.serve(ws_handler, "0.0.0.0", 8765):
        print("[WS] Chat & Coordination Server aktif di port 8765")
        await asyncio.Future()


if __name__ == "__main__":
    asyncio.run(main())
