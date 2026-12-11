#!/usr/bin/env python3
import os
import sys
import re
import json
import html
import time
import urllib.request
import urllib.parse

BASE_DIR = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
sys.path.insert(0, os.path.join(BASE_DIR, "core"))

from engine import (
    evaluate_order,
    evaluate_route,
    evaluate_screen,
    get_vehicle,
    cost_per_km,
    normalize_district,
)
from vehicles import VEHICLES, ACTIVE_VEHICLE
from districts import DISTRICTS

DATA_DIR = os.path.join(BASE_DIR, "data")
STATE_FILE = os.path.join(DATA_DIR, "telegram_state.json")
BOT_TOKEN = os.environ.get("TELEGRAM_BOT_TOKEN", "").strip()
ALLOWED_USERS = {
    int(x) for x in os.environ.get("TELEGRAM_ALLOWED_USERS", "").split(",") if x.strip().isdigit()
}
DEFAULT_POS = (-6.3889, 106.8614)


def load_state():
    try:
        if os.path.exists(STATE_FILE):
            with open(STATE_FILE, "r", encoding="utf-8") as f:
                return json.load(f)
    except Exception:
        pass
    return {"users": {}}


def save_state(state):
    try:
        os.makedirs(DATA_DIR, exist_ok=True)
        with open(STATE_FILE, "w", encoding="utf-8") as f:
            json.dump(state, f, indent=2)
    except Exception:
        pass


def get_user_cfg(state, user_id):
    uid = str(user_id)
    if uid not in state["users"]:
        state["users"][uid] = {
            "vehicle": ACTIVE_VEHICLE,
            "pos": list(DEFAULT_POS),
            "pos_label": "Cilodong (default)",
        }
    return state["users"][uid]


def tg_api(method, payload):
    if not BOT_TOKEN:
        return {}
    url = f"https://api.telegram.org/bot{BOT_TOKEN}/{method}"
    data = urllib.parse.urlencode(payload).encode("utf-8")
    req = urllib.request.Request(url, data=data)
    with urllib.request.urlopen(req, timeout=25) as resp:
        return json.loads(resp.read().decode("utf-8"))


def send_reply(chat_id, text):
    tg_api("sendMessage", {"chat_id": chat_id, "text": text, "parse_mode": "HTML"})


def format_card(res, title, vehicle_code):
    if not res.get("ok"):
        return f"⚠️ <b>MANUAL CHECK</b>\n{html.escape(title)}\nReason: <code>{html.escape(res.get('reason', 'unknown'))}</code>"
    v = get_vehicle(vehicle_code)
    badge = "✅ <b>TAKE ORDER</b>" if res["take"] else "❌ <b>REJECT ORDER</b>"
    lines = [
        badge,
        f"<b>{html.escape(title)}</b>",
        f"🚗 {html.escape(v['name'])} (Rp{cost_per_km(v):,.0f}/km)",
        f"• Gross Fare : <b>Rp{res['fare']:,.0f}</b>",
        f"• Net Profit : <b>Rp{res['profit']:,.0f}</b>",
        f"• Distance   : pickup <b>{res['pickup_km']:.1f} km</b> | dropoff <b>{res['dropoff_km']:.1f} km</b>",
        f"• Est. Time  : {res['minutes']:.0f} min (<b>Rp{res['hourly_rate']:,.0f}/hr</b>)",
    ]
    if res["reasons"]:
        lines.append("• Note       : " + html.escape("; ".join(res["reasons"])))
    return "\n".join(lines)


def handle_message(msg, state):
    chat_id = msg["chat"]["id"]
    user = msg.get("from") or {}
    user_id = user.get("id")
    if not ALLOWED_USERS or (user_id not in ALLOWED_USERS):
        # Whitelist wajib: tanpa TELEGRAM_ALLOWED_USERS bot menolak semua user
        # agar bot tidak bisa dipakai orang asing bila env lupa diisi.
        send_reply(chat_id, f"⛔ Unauthorized user ID: <code>{user_id}</code>")
        return
    cfg = get_user_cfg(state, user_id)

    if "location" in msg:
        loc = msg["location"]
        lat, lon = float(loc["latitude"]), float(loc["longitude"])
        cfg["pos"] = [lat, lon]
        cfg["pos_label"] = f"GPS ({lat:.4f}, {lon:.4f})"
        save_state(state)
        send_reply(chat_id, f"📍 Position updated to <b>{cfg['pos_label']}</b>")
        return

    text = (msg.get("text") or "").strip()
    if not text:
        return
    low = text.lower()

    if low.startswith("/vehicle") or low.startswith("/v"):
        parts = text.split(maxsplit=1)
        if len(parts) == 1:
            items = "\n".join(f"• <code>{k}</code> — {v['name']}" for k, v in VEHICLES.items())
            send_reply(chat_id, f"🚗 <b>Available Vehicles:</b>\n{items}")
            return
        code = parts[1].strip()
        if code not in VEHICLES:
            send_reply(chat_id, f"⚠️ Unknown vehicle code <code>{html.escape(code)}</code>")
            return
        cfg["vehicle"] = code
        save_state(state)
        send_reply(chat_id, f"✅ Switched active vehicle to <b>{html.escape(VEHICLES[code]['name'])}</b>")
        return

    m_num = re.match(
        r"^(\d+(?:[.,]\d+)?)\s+(\d+(?:[.,]\d+)?)\s+([\d.,]+)(?:\s+(goods|barang|passenger|penumpang|g|p))?$",
        low,
    )
    if m_num:
        p_km = float(m_num.group(1).replace(",", "."))
        d_km = float(m_num.group(2).replace(",", "."))
        fare = int(re.sub(r"\D", "", m_num.group(3)) or "0")
        flag = m_num.group(4) or "passenger"
        order_type = "goods" if flag in ("goods", "barang", "g") else "passenger"
        res = evaluate_order(p_km, d_km, fare, order_type, cfg["vehicle"])
        send_reply(chat_id, format_card(res, f"Manual ({order_type})", cfg["vehicle"]))
        return

    m_llm = re.match(r"^(?:\[.*?\]\s*)?(.+?)\s*>\s*(.+?)\s+(?:rp\s*)?([\d.,]{4,})$", text, re.I)
    if m_llm:
        origin, dest = m_llm.group(1).strip(), m_llm.group(2).strip()
        fare = int(re.sub(r"\D", "", m_llm.group(3)) or "0")
        res = evaluate_route(tuple(cfg["pos"]), origin, dest, fare, "goods", cfg["vehicle"])
        send_reply(chat_id, format_card(res, f"{origin} → {dest}", cfg["vehicle"]))
        return

    if "\n" in text or any(k in low for k in ("lalamove", "gocar", "gojek", "grab", "maxim", "jarak perjalanan")):
        res = evaluate_screen(text, cfg["vehicle"])
        if res.get("ok"):
            send_reply(chat_id, format_card(res, f"{res.get('app', 'Screen')} Order", cfg["vehicle"]))
            return

    tokens = text.split()
    order_type = "goods" if tokens[-1].lower() in ("goods", "barang", "g") else "passenger"
    if tokens[-1].lower() in ("goods", "barang", "g", "passenger", "penumpang", "p"):
        tokens = tokens[:-1]

    if len(tokens) in (3, 4) and re.sub(r"\D", "", tokens[-1]).isdigit():
        fare = int(re.sub(r"\D", "", tokens[-1]))
        if len(tokens) == 4:
            pos_key = normalize_district(tokens[0])
            if not pos_key:
                send_reply(chat_id, f"⚠️ Unknown district: <code>{html.escape(tokens[0])}</code>")
                return
            pos_coord = DISTRICTS[pos_key]
            origin, dest = tokens[1], tokens[2]
        else:
            pos_coord = tuple(cfg["pos"])
            origin, dest = tokens[0], tokens[1]
        res = evaluate_route(pos_coord, origin, dest, fare, order_type, cfg["vehicle"])
        send_reply(chat_id, format_card(res, f"{origin} → {dest}", cfg["vehicle"]))
        return


def main():
    if not BOT_TOKEN:
        print("Error: set TELEGRAM_BOT_TOKEN environment variable first.")
        sys.exit(1)
    state = load_state()
    offset = 0
    print("Telegram bot polling started...")
    while True:
        try:
            res = tg_api("getUpdates", {"timeout": 20, "offset": offset})
            for upd in res.get("result", []):
                offset = upd["update_id"] + 1
                if "message" in upd:
                    handle_message(upd["message"], state)
        except Exception:
            time.sleep(3)


if __name__ == "__main__":
    main()
