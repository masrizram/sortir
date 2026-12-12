#!/usr/bin/env python3
import sys
import os
import json
import hashlib

BASE = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
sys.path.insert(0, os.path.join(BASE, "core"))
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from engine import evaluate_screen
from bridge import detect_ui_executor, get_screen_info, safe_tap_xy, safe_swipe_xy

DATA = os.path.join(BASE, "data")
CALIBRATION_FILE = os.path.join(DATA, "calibration.json")
HISTORY_FILE = os.path.join(DATA, "tap_history.txt")

ALLOWED_APPS = (
    "com.gojek.partner",
    "com.gojek.app",
    "com.grabtaxi.driver2",
    "com.taxsee.driver",
    "com.lalamove.global.driver.sea",
)

SAFE_BUTTONS = {
    "com.gojek.partner": ["Terima"],
    "com.gojek.app": ["Terima"],
    "com.grabtaxi.driver2": ["Terima"],
    "com.taxsee.driver": ["Minta Order"],
    "com.lalamove.global.driver.sea": ["Ambil Order", "Terima", "Geser untuk mengambil pesanan"],
}

DANGEROUS_WORDS = [
    "batal", "batalkan", "tolak", "abaikan", "selesai",
    "laporkan", "batalkan pesanan", "cancel", "decline"
]


def _load_calibration():
    try:
        if os.path.exists(CALIBRATION_FILE):
            return json.load(open(CALIBRATION_FILE))
    except Exception:
        pass
    return {}


def find_button(button_label, nodes=None):
    target = button_label.lower()
    if nodes:
        for n in nodes:
            lbl = ((n.get("text") or "") + " " + (n.get("contentDesc") or "")).strip().lower()
            if target in lbl and not any(bad in lbl for bad in DANGEROUS_WORDS):
                c = n.get("center")
                if isinstance(c, dict) and "x" in c:
                    return int(c["x"]), int(c["y"]), n.get("bounds")
    cal = _load_calibration()
    if button_label in cal and isinstance(cal[button_label], list) and len(cal[button_label]) >= 2:
        return int(cal[button_label][0]), int(cal[button_label][1]), None
    return None


def execute(dry_run=True):
    pkg, text, nodes = get_screen_info()
    if pkg not in ALLOWED_APPS:
        return {"ok": False, "reason": f"foreground app not a driver app ({pkg or 'unknown'})"}

    res = evaluate_screen(text)
    if not res.get("ok"):
        return {"ok": False, "reason": "incomplete screen text: " + res.get("reason", "")}
    if not res["take"]:
        return {"ok": False, "reason": "order rejected: " + "; ".join(res["reasons"])}

    candidates = SAFE_BUTTONS.get(pkg, [])
    order_hash = hashlib.md5((pkg + text[:240]).encode()).hexdigest()
    history = ""
    if os.path.exists(HISTORY_FILE):
        with open(HISTORY_FILE, "r") as f:
            history = f.read()
    if order_hash in history:
        return {"ok": False, "reason": "duplicate order already tapped (guard 5)"}

    for btn_name in candidates:
        found = find_button(btn_name, nodes)
        if not found:
            continue
        cx, cy, bounds = found
        is_swipe = "geser" in btn_name.lower()
        if dry_run:
            return {
                "ok": True,
                "dry_run": True,
                "action": "swipe" if is_swipe else "tap",
                "button": btn_name,
                "position": [cx, cy],
                "profit": res["profit"],
                "message": "READY (dry-run, no touch sent)",
            }
        if is_swipe:
            end_x = bounds[2] - 30 if bounds else cx + 480
            sent = safe_swipe_xy(cx, cy, end_x, cy)
        else:
            sent = safe_tap_xy(cx, cy)
        if not sent:
            return {"ok": False, "reason": "touch injection failed"}
        os.makedirs(DATA, exist_ok=True)
        # Tulis hash baru + potong riwayat agar file tidak tumbuh tanpa batas.
        lines = [ln for line in history.splitlines() if (ln := line.strip())]
        lines.append(order_hash)
        with open(HISTORY_FILE, "w") as f:
            f.write("\n".join(lines[-500:]) + "\n")
        return {
            "ok": True,
            "action": "swipe" if is_swipe else "tap",
            "button": btn_name,
            "position": [cx, cy],
            "profit": res["profit"],
            "message": "EXECUTED",
        }
    return {"ok": False, "reason": "safe accept button not found on screen"}


if __name__ == "__main__":
    # entry point CLI: dry-run default, --tap untuk menekan, --calibrate untuk
    # `python3 android/safe_tap.py` tidak menghasilkan apa pun.
    import argparse
    import json as _json

    ap = argparse.ArgumentParser(description="Safe tap order dengan 5 pengaman")
    ap.add_argument("--tap", action="store_true", help="benar-benar menekan (default dry-run)")
    ap.add_argument("--calibrate", action="store_true", help="rekam posisi tombol dari layar sekarang")
    a = ap.parse_args()

    if a.calibrate:
        _pkg, _txt, _nodes = get_screen_info()
        print("app:", _pkg or "(tidak terbaca)")
        simpan = {}
        for p, labels in SAFE_BUTTONS.items():
            for lbl in labels:
                got = find_button(lbl, _nodes)
                if got:
                    simpan[lbl] = [got[0], got[1]]
                    print("  tombol '{}' -> {}".format(lbl, [got[0], got[1]]))
        if simpan:
            os.makedirs(DATA, exist_ok=True)
            with open(CALIBRATION_FILE, "w") as f:
                _json.dump(simpan, f, indent=2)
            print("kalibrasi tersimpan:", CALIBRATION_FILE)
        else:
            print("tidak ada tombol terbaca — pastikan layar order tampil")
    else:
        print(_json.dumps(execute(dry_run=not a.tap), ensure_ascii=False, indent=2))
