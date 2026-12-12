#!/usr/bin/env python3
import sys
import os
import json
import time
import hashlib
import re

BASE = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
sys.path.insert(0, os.path.join(BASE, "core"))
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from engine import evaluate_route, evaluate_screen
from bridge import (
    APP_PACKAGES, get_location, get_notifications,
    send_notification, launch_app, get_screen_info, env_status, open_package
)
import safe_tap
from lock import Lock

DATA_DIR = os.path.join(BASE, "data")
RUNNING_FLAG = os.path.join(DATA_DIR, "RUNNING")
ENABLED_APPS_FILE = os.path.join(DATA_DIR, "ENABLED_APPS")
AUTO_OPEN_FLAG = os.path.join(DATA_DIR, "AUTO_OPEN")
AUTO_TAP_FLAG = os.path.join(DATA_DIR, "AUTO_TAP")
SEEN_FILE = os.path.join(DATA_DIR, "seen.json")
LOG_FILE = os.path.join(DATA_DIR, "decisions.log")

SEEN_TTL_SEC = 900

ORDER_KEYWORDS = (
    "order", "pesanan", "trip", "jemput", "penumpang",
    "masuk", "permintaan", "gocar", "grabcar", "maxim", "rp"
)


def _load_seen():
    now = time.time()
    try:
        if os.path.exists(SEEN_FILE):
            data = json.load(open(SEEN_FILE))
            return {k: v for k, v in data.items() if (now - v) < SEEN_TTL_SEC}
    except Exception:
        pass
    return {}


def _save_seen(seen):
    try:
        os.makedirs(DATA_DIR, exist_ok=True)
        with open(SEEN_FILE, "w") as f:
            json.dump(seen, f)
    except Exception:
        pass


def append_log(entry):
    os.makedirs(DATA_DIR, exist_ok=True)
    with open(LOG_FILE, "a") as f:
        f.write(f"{time.strftime('%H:%M:%S')} {entry}\n")


def get_notification_orders(nodes):
    """Ambil order dari PANEL NOTIFIKASI aplikasi yang sedang terbuka.
    Diuji pada Lalamove: saat app difokuskan, app membuka panel notifikasinya
    sendiri sehingga layar order tidak tampil. Format:
        "[Barang] Asal > Tujuan" diikuti "Segera Rp51.600 Pesanan cepat!"
    Kadang ada bonus: "Segera Rp78.555 + Rp2.935 Pesanan cepat!" -> tarif dijumlah.
    """
    hasil = []
    texts = [((n.get("text") or "") + " " + (n.get("contentDesc") or "")).strip()
             for n in nodes]
    for i, raw in enumerate(texts):
        if raw.startswith("Notifikasi "):
            continue        # baris ringkasan status bar, bukan kartu order
        m = re.match(r"\[(?:Barang|Penumpang|Motor|Mobil)\]\s*(.+?)\s*>\s*(.+)$", raw)
        if not m:
            continue
        origin, dest = m.group(1).strip(), m.group(2).strip()
        fare = 0
        # kartu order berurutan; cari tarif sampai 7 baris ke depan
        for j in range(i + 1, min(i + 7, len(texts))):
            mm = re.search(r"Rp\s*([\d.]{3,})", texts[j])
            if not mm:
                continue
            fare = int(mm.group(1).replace(".", ""))
            mm2 = re.search(r"\+\s*Rp\s*([\d.]{3,})", texts[j])
            if mm2:
                fare += int(mm2.group(1).replace(".", ""))
            break
        if fare >= 5000:
            hasil.append(dict(origin=origin, dest=dest, fare=fare))
    return hasil


def handle_lalamove(pos, title, body):
    # KUNCI GLOBAL: satu siklus buka-baca-tekan pada satu waktu (#6)
    with Lock(timeout=6) as ok:
        if not ok:
            append_log("[Lalamove] lewat: proses lain sedang menangani order (mutex)")
            return True
        return _handle_lalamove(pos, title, body)


def _handle_lalamove(pos, title, body):
    m = re.match(r"\[.*?\]\s*(.+?)\s*>\s*(.+)", title)
    mf = re.search(r"Rp\s*([\d.]{4,})", body)
    if not (m and mf and pos):
        return False
    origin, dest = m.group(1).strip(), m.group(2).strip()
    fare = int(mf.group(1).replace(".", ""))
    res = evaluate_route(pos, origin, dest, fare, "goods")
    if not res.get("ok"):
        send_notification(
            "? MANUAL CHECK Lalamove",
            "{} > {} Rp{:,} — kecamatan belum ada di tabel. Cek: jemput vs hantar.".format(
                origin, dest, fare))
        append_log(f"[Lalamove] {origin}>{dest} Rp{fare} MANUAL_CHECK ({res.get('reason', '')})")
        return True
    verdict = "TAKE" if res["take"] else "REJECT"
    append_log(
        f"[Lalamove] {origin}>{dest} Rp{fare} p{res['pickup_km']:.1f} d{res['dropoff_km']:.1f} "
        f"profit{res['profit']:,.0f} {verdict}"
    )
    if res["take"]:
        send_notification(
            f"TAKE Lalamove — +Rp{res['profit']:,.0f}",
            f"{origin} > {dest} | p {res['pickup_km']:.1f}km d {res['dropoff_km']:.1f}km | Rp{res['hourly_rate']:,.0f}/hr"
        )
        if os.path.exists(AUTO_OPEN_FLAG) or os.path.exists(AUTO_TAP_FLAG):
            open_package(APP_PACKAGES["lalamove"])
            if os.path.exists(AUTO_TAP_FLAG):
                time.sleep(1.2)  # beri waktu aplikasi cold-start sebelum layar dibaca
                tap_res = safe_tap.execute(dry_run=False)
                append_log(f"[Lalamove] AUTO_TAP -> {tap_res.get('message') or tap_res.get('reason')}")
    return True


def handle_passenger_app(tag, title, body, pkg_override=None):
    with Lock(timeout=6) as ok:
        if not ok:
            append_log(f"[{tag}] lewat: proses lain sedang menangani order (mutex)")
            return True
        return _handle_passenger_app(tag, title, body, pkg_override)


def _handle_passenger_app(tag, title, body, pkg_override=None):
    combined = f"{title} {body}".lower()
    if not any(kw in combined for kw in ORDER_KEYWORDS):
        return False
    pkg = pkg_override or APP_PACKAGES[tag]
    if os.path.exists(AUTO_OPEN_FLAG) or os.path.exists(AUTO_TAP_FLAG):
        open_package(pkg)
        for _ in range(8):          # tunggu app benar-benar di depan layar (maks 6 detik)
            time.sleep(1.0)
            if get_screen_info()[0] == pkg:
                break
    fg_pkg, text, _ = get_screen_info()
    if fg_pkg != pkg or not text.strip():
        # app driver di layar, tapi layar sedang menampilkan halaman
        # ON/OFF (belum ada order). Jangan kirim alarm yang menyesatkan.
        if fg_pkg == pkg and text.strip():
            idle = ("offline" in text.lower() or "online" in text.lower()
                    or "selesaikan trip" in text.lower())
            append_log(f"[{tag}] app di layar, belum ada tawaran order"
                       + (" (status offline/online)" if idle else ""))
            return True
        send_notification(f"{tag.upper()} ORDER", f"{title} — open app to inspect")
        append_log(f"[{tag}] notif: {title[:50]} (screen not readable)")
        return True
    res = evaluate_screen(text, default_type=None)  # biarkan parser menentukan tipe order
    if not res.get("ok"):
        send_notification(
            "? MANUAL CHECK {}".format(tag.upper()),
            "Layar tidak terbaca lengkap ({}). Buka app dan cek: tarif vs jarak jemput.".format(
                res.get('reason', ''))
        )
        append_log(f"[{tag}] screen incomplete: {res.get('reason', '')}")
        return True
    verdict = "TAKE" if res["take"] else "REJECT"
    append_log(
        f"[{tag}] fare Rp{res['fare']:,.0f} p{res['pickup_km']:.1f} d{res['dropoff_km']:.1f} "
        f"profit{res['profit']:,.0f} {verdict}"
    )
    if res["take"]:
        send_notification(
            f"TAKE {tag.upper()} — +Rp{res['profit']:,.0f}",
            f"Fare Rp{res['fare']:,.0f} | p {res['pickup_km']:.1f}km d {res['dropoff_km']:.1f}km | Rp{res['hourly_rate']:,.0f}/hr"
        )
        if os.path.exists(AUTO_TAP_FLAG):
            tap_res = safe_tap.execute(dry_run=False)
            append_log(f"[{tag}] AUTO_TAP -> {tap_res.get('message') or tap_res.get('reason')}")
    return True


def scan_layar_lalamove(pos, active, seen=None):
    """Baca layar Lalamove (panel notifikasi / daftar order) -> putusan."""
    if "lalamove" not in active:
        return False
    pkg, text, nodes = get_screen_info()
    if "lalamove" not in pkg:
        return False
    orders = get_notification_orders(nodes)
    diproses = False
    for o in orders:
        # Dedup: order yang sama (asal|tujuan|tarif) jangan diputus ulang
        # selama TTL-nya belum habis — cegah spam notif tiap siklus.
        key = hashlib.md5(f"layar|{o['origin']}|{o['dest']}|{o['fare']}".encode()).hexdigest()
        if seen is not None:
            if key in seen and (time.time() - seen[key]) < SEEN_TTL_SEC:
                continue
            seen[key] = time.time()
        res = evaluate_route(pos, o["origin"], o["dest"], o["fare"], "goods")
        tag = f"{o['origin']}>{o['dest']}"
        if not res.get("ok"):
            send_notification("? MANUAL CHECK Lalamove",
                              f"{tag} Rp{o['fare']:,} — {res.get('reason', '')}")
            append_log(f"[Lalamove-screen] {tag} Rp{o['fare']} MANUAL_CHECK")
            diproses = True
            continue
        verdict = "TAKE" if res["take"] else "REJECT"
        append_log(f"[Lalamove-screen] {tag} Rp{o['fare']} "
                   f"p{res['pickup_km']:.1f} d{res['dropoff_km']:.1f} "
                   f"profit{res['profit']:,.0f} {verdict}")
        if res["take"]:
            send_notification(
                f"TAKE Lalamove — +Rp{res['profit']:,.0f}",
                f"{tag} | p {res['pickup_km']:.1f}km d {res['dropoff_km']:.1f}km "
                f"| Rp{res['hourly_rate']:,.0f}/hr")
        diproses = True
    return diproses


def process_batch_once(pos, notifs, active, seen):
    updated = False
    for item in notifs:
        pk = item.get("package", "")
        tag = (
            "lalamove" if "lalamove" in pk else
            "gojek" if "gojek" in pk else
            "grab" if "grabtaxi" in pk else
            "maxim" if "taxsee" in pk else None
        )
        if not tag or tag not in active:
            continue
        title = (item.get("title") or "").strip()
        body = (item.get("body") or "").strip()
        if not (title or body):
            continue
        key = hashlib.md5(f"{tag}|{title}|{body}".encode()).hexdigest()
        if key in seen and (time.time() - seen[key]) < SEEN_TTL_SEC:
            continue
        handled = (
            handle_lalamove(pos, title, body)
            if tag == "lalamove"
            else handle_passenger_app(tag, title, body, pkg_override=pk)
        )
        if handled:
            seen[key] = time.time()
            updated = True
    if updated:
        _save_seen(seen)
    return updated


def main():
    os.makedirs(DATA_DIR, exist_ok=True)
    status = env_status()
    append_log(f"[SYSTEM] watcher started | {json.dumps(status)}")
    seen = _load_seen()
    while os.path.exists(RUNNING_FLAG):
        active = {"lalamove", "gojek", "grab", "maxim"}
        if os.path.exists(ENABLED_APPS_FILE):
            try:
                raw = open(ENABLED_APPS_FILE).read().strip().lower()
                if raw:
                    active = {x.strip() for x in raw.split(",") if x.strip()}
            except Exception:
                pass
        pos, _ = get_location(max_age=45)
        notifs = get_notifications(max_items=40)
        process_batch_once(pos, notifs, active, seen)
        scan_layar_lalamove(pos, active, seen)   # panel notifikasi / daftar order Lalamove
        time.sleep(2.5)
    append_log("[SYSTEM] watcher stopped cleanly")


if __name__ == "__main__":
    main()
