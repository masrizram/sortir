#!/usr/bin/env python3
import os
import re
import sys
import json
import time
import shutil
import random
import subprocess
import xml.etree.ElementTree as ET

BASE = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
DATA = os.path.join(BASE, "data")
LAST_POS_FILE = os.path.join(DATA, "last_pos.json")
UI_XML_PATH = "/sdcard/.sortir_ui.xml"

APP_PACKAGES = {
    "lalamove": "com.lalamove.global.driver.sea",
    "gojek": "com.gojek.partner",      # driver = com.gojek.partner (bukan app customer)
    "gopartner": "com.gojek.partner",
    "grab": "com.grabtaxi.driver2",
    "maxim": "com.taxsee.driver",
}

# paket alternatif: kalau com.gojek.partner tidak terpasang, coba com.gojek.app
PKG_ALIASES = {
    "gojek": ["com.gojek.partner", "com.gojek.app"],
    "gopartner": ["com.gojek.partner", "com.gojek.app"],
}

# Grab adalah App Bundle: aktivitas LAUNCHER tidak bisa dipanggil via intent
# (`No Activity found to handle Intent ... pkg=com.grabtaxi.driver2`).
# Deep-link inilah satu-satunya jalur yang terbukti membuka app-nya.
DEEP_LINKS = {
    "com.grabtaxi.driver2": ["grabdriver://"],
}

# paket yang boleh dipakai sebagai sumber data lokasi/aksi (driver, bukan customer)
DRIVER_PACKAGES = (
    "com.lalamove.global.driver.sea",
    "com.gojek.partner",
    "com.gojek.app",
    "com.grabtaxi.driver2",
    "com.taxsee.driver",
)

_POS_CACHE = {"ts": 0.0, "pos": None, "source": ""}


def run_cmd(cmd, timeout=10):
    try:
        res = subprocess.run(cmd, capture_output=True, text=True, timeout=timeout)
        return res.stdout or ""
    except Exception:
        return ""


def has_bin(name):
    return shutil.which(name) is not None


_EXECUTOR_CACHE = {"ts": 0.0, "mode": "none"}
_EXECUTOR_TTL_SEC = 30.0


def detect_ui_executor():
    # Hasil di-cache: deteksi men-subprocess (su/rish/adb) yang lambat jika
    # dipanggil tiap siklus watcher. Cache 30 detik cukup cepat mengikuti
    # perubahan lingkungan (mis. adb baru terhubung) tanpa membebani CPU.
    now = time.time()
    if now - _EXECUTOR_CACHE["ts"] < _EXECUTOR_TTL_SEC:
        return _EXECUTOR_CACHE["mode"]
    mode = _detect_ui_executor_uncached()
    _EXECUTOR_CACHE.update({"ts": now, "mode": mode})
    return mode


def _detect_ui_executor_uncached():
    if has_bin("android-a11y-cli"):
        return "nanomuse"
    if has_bin("su") and "uid=0" in run_cmd(["su", "-c", "id"], timeout=3):
        return "root"
    if has_bin("rish") and "uid=" in run_cmd(["rish", "-c", "id"], timeout=3):
        return "shizuku"
    if has_bin("adb") and run_cmd(["adb", "get-state"], timeout=3).strip() == "device":
        return "adb"
    return "none"


def shell_priv(cmd_str, timeout=10):
    mode = detect_ui_executor()
    if mode == "root":
        return run_cmd(["su", "-c", cmd_str], timeout=timeout)
    if mode == "shizuku":
        return run_cmd(["rish", "-c", cmd_str], timeout=timeout)
    if mode == "adb":
        return run_cmd(["adb", "shell", cmd_str], timeout=timeout)
    return run_cmd(["sh", "-c", cmd_str], timeout=timeout)


def env_status():
    notif = ("nanomuse" if has_bin("android-notification")
             else "termux-api" if has_bin("termux-notification-list")
             else "none")
    loc = ("nanomuse" if has_bin("android-location")
           else "termux-api" if has_bin("termux-location")
           else "none")
    ui = detect_ui_executor()
    return {
        "notifications": notif,
        "location": loc,
        "ui_executor": ui,
        "can_watch": notif != "none",
        "can_autotap": ui != "none",
    }


def _save_pos(pos, source):
    try:
        os.makedirs(DATA, exist_ok=True)
        with open(LAST_POS_FILE, "w") as f:
            json.dump({"lat": pos[0], "lon": pos[1], "source": source, "ts": time.time()}, f)
    except Exception:
        pass


def _load_fallback_pos():
    try:
        if os.path.exists(LAST_POS_FILE):
            d = json.load(open(LAST_POS_FILE))
            return (float(d["lat"]), float(d["lon"])), d.get("source", "cache")
    except Exception:
        pass
    return (-6.3889, 106.8614), "default-depok"


def get_location(max_age=45):
    now = time.time()
    if _POS_CACHE["pos"] and (now - _POS_CACHE["ts"]) < max_age:
        return _POS_CACHE["pos"], _POS_CACHE["source"]
    pos, source = None, ""
    if has_bin("android-location"):
        out = run_cmd(["android-location", "current", "--compact"], timeout=8)
        idx = out.find("{")
        if idx >= 0:
            try:
                d = json.loads(out[idx:])
                pos = (float(d["latitude"]), float(d["longitude"]))
                source = d.get("address", "nanomuse")
            except Exception:
                pass
    elif has_bin("termux-location"):
        for provider in ("network", "gps"):
            out = run_cmd(["termux-location", "-p", provider, "-r", "once"], timeout=6)
            idx = out.find("{")
            if idx >= 0:
                try:
                    d = json.loads(out[idx:])
                    if "latitude" in d and "longitude" in d:
                        pos = (float(d["latitude"]), float(d["longitude"]))
                        source = provider
                        break
                except Exception:
                    pass
    if pos:
        _POS_CACHE.update({"ts": now, "pos": pos, "source": source})
        _save_pos(pos, source)
        return pos, source
    return _load_fallback_pos()


def get_notifications(max_items=40):
    if has_bin("android-notification"):
        out = run_cmd(["android-notification", "list", "--max", str(max_items), "--compact"], timeout=8)
        idx = out.find("{")
        if idx >= 0:
            try:
                return json.loads(out[idx:]).get("notifications", [])
            except Exception:
                return []
    if has_bin("termux-notification-list"):
        out = run_cmd(["termux-notification-list"], timeout=8)
        idx = out.find("[")
        if idx >= 0:
            try:
                raw = json.loads(out[idx:])
                return [
                    {
                        "package": item.get("packageName", ""),
                        "title": item.get("title", ""),
                        "body": item.get("content", "") or item.get("text", ""),
                        "id": str(item.get("id", "")),
                    }
                    for item in raw[:max_items]
                ]
            except Exception:
                return []
    return []


def send_notification(title, body, notif_id="sortir-alert"):
    if has_bin("android-notification"):
        subprocess.run(["android-notification", "send", "--title", title, "--body", body], capture_output=True)
    elif has_bin("termux-notification"):
        subprocess.run([
            "termux-notification", "--id", notif_id, "--title", title,
            "--content", body, "--priority", "high", "--sound"
        ], capture_output=True)


def _tunggu_pkg(pkg, detik=3.0):
    """Cek apakah paket benar-benar di depan layar."""
    akhir = time.time() + detik
    while time.time() < akhir:
        if get_screen_info()[0] == pkg:
            return True
        time.sleep(0.4)
    return False


def open_package(pkg, verifikasi=True, maks_percobaan=3):
    """Buka app driver dan PASTIKAN layarnya berganti.

    Hasil uji nyata 2026-12-11 (Xiaomi/Android 11+):
    - Gojek / Maxim / Lalamove -> intent LAUNCHER cukup, terbuka <2 detik.
    - Grab = App Bundle: aktivitas LAUNCHER tidak bisa dipanggil
      ("No Activity found to handle Intent ... pkg=com.grabtaxi.driver2"),
      jadi DEEP_LINKS (grabdriver://) adalah jalur utamanya.
      Bila task Grab sudah ada di belakang, app baru memunculkan layarnya
      setelah ~3-6 detik, jadi verifikasi harus sabar.
    - Kalau semua gagal -> HOME lalu ulangi (mengangkat task yang tertahan).

    Mengembalikan True hanya bila layar BENAR-BENAR berganti.
    """
    if not pkg or not has_bin("android-open"):
        return False

    intent = ("intent:#Intent;action=android.intent.action.MAIN;"
              "category=android.intent.category.LAUNCHER;package=" + pkg + ";end")
    home = ("intent:#Intent;action=android.intent.action.MAIN;"
            "category=android.intent.category.HOME;end")
    deep = DEEP_LINKS.get(pkg, [])

    def cocok():
        return get_screen_info()[0] == pkg

    jalur_utama = deep + [intent]
    for ke in range(maks_percobaan):
        for link in jalur_utama:
            run_cmd(["android-open", link], timeout=8)
            if not verifikasi:
                return True
            akhir = time.time() + 7.0        # app kadang baru muncul 3-6 detik
            while time.time() < akhir:
                if cocok():
                    return True
                time.sleep(0.5)
        # jalur terakhir: HOME dulu, lalu ulangi
        run_cmd(["android-open", home], timeout=6)
        time.sleep(1.5)
        for link in jalur_utama:
            run_cmd(["android-open", link], timeout=8)
            akhir = time.time() + 8.0
            while time.time() < akhir:
                if cocok():
                    return True
                time.sleep(0.5)
    return False


def launch_app(pkg):
    if not pkg:
        return False
    # fallback paket (mis. gojek driver tidak terpasang -> coba app customer)
    tag = next((k for k, v in APP_PACKAGES.items() if v == pkg), None)
    candidates = PKG_ALIASES.get(tag, [pkg]) if tag else [pkg]

    mode = detect_ui_executor()
    for p in candidates:
        # 1) deep-link dulu (wajib untuk Grab = App Bundle)
        for link in DEEP_LINKS.get(p, []):
            if has_bin("android-open"):
                r = run_cmd(["android-open", link], timeout=8)
                if "no_handler" not in r:
                    return True
        # 2) jalur normal
        if mode in ("root", "shizuku", "adb"):
            out = shell_priv(f"monkey -p {p} -c android.intent.category.LAUNCHER 1", timeout=6)
            if "No activities found" not in out:
                return True
        elif has_bin("android-open"):
            # market://... membuka Play Store, BUKAN app-nya.
            # Intent eksplisit dengan package terbukti membuka app driver.
            intent = ("intent:#Intent;action=android.intent.action.MAIN;"
                      "category=android.intent.category.LAUNCHER;package=" + p + ";end")
            r = run_cmd(["android-open", intent], timeout=8)
            if "no_handler" not in r and "error" not in r.lower():
                return True
        elif has_bin("am"):
            subprocess.run(
                ["am", "start", "--user", "0", "-a", "android.intent.action.MAIN",
                 "-c", "android.intent.category.LAUNCHER", "-p", p],
                capture_output=True, timeout=6
            )
            return True
    return False


def get_screen_info():
    mode = detect_ui_executor()
    if mode == "none":
        return "", "", []
    if mode == "nanomuse":
        # `android-a11y-cli tree` tidak ada; pakai `ui dump`.
        # Catatan: `-o <file>` tidak benar-benar menulis file di proot,
        # jadi JSON ditangkap dari stdout.
        raw = run_cmd(["android-a11y-cli", "ui", "dump"], timeout=15)
        idx = raw.find("{")
        if idx < 0:
            return "", "", []
        try:
            d = json.loads(raw[idx:])["data"]
        except Exception:
            return "", "", []
        nodes = d.get("nodes", [])
        pkg = d.get("packageName", "")
        if not pkg:
            # ambil paket dari node aplikasi (bukan system/systemui)
            for n in nodes:
                p = n.get("packageName", "")
                if p and not p.startswith("com.android.systemui") and p != "android":
                    pkg = p
                    break
        texts = []
        for n in nodes:
            t = (n.get("text") or "").strip()
            cd = (n.get("contentDesc") or "").strip()
            if t:
                texts.append(t)
            elif cd and not cd.lower().startswith("notifikasi "):
                texts.append(cd)
        return pkg, "\n".join(texts), nodes

    win_out = shell_priv("dumpsys window windows | grep -E 'mCurrentFocus|mFocusedApp'", timeout=4)
    m_pkg = re.search(r"([a-zA-Z0-9_]+(?:\.[a-zA-Z0-9_]+)+)/", win_out)
    pkg = m_pkg.group(1) if m_pkg else ""

    xml_raw = shell_priv(
        f"uiautomator dump {UI_XML_PATH} >/dev/null 2>&1 && cat {UI_XML_PATH}",
        timeout=7,
    )
    x_start = xml_raw.find("<hierarchy")
    if x_start < 0:
        return pkg, "", []

    nodes = []
    texts = []
    try:
        root = ET.fromstring(xml_raw[x_start:])
        for el in root.iter("node"):
            t = (el.attrib.get("text") or "").strip()
            cd = (el.attrib.get("content-desc") or "").strip()
            if not pkg and el.attrib.get("package"):
                pkg = el.attrib.get("package", "")
            if t:
                texts.append(t)
            elif cd:
                texts.append(cd)
            mb = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", el.attrib.get("bounds", ""))
            if mb:
                x1, y1, x2, y2 = map(int, mb.groups())
                nodes.append({
                    "text": t,
                    "contentDesc": cd,
                    "bounds": (x1, y1, x2, y2),
                    "center": {"x": (x1 + x2) // 2, "y": (y1 + y2) // 2},
                })
    except Exception:
        return pkg, "", []

    return pkg, "\n".join(texts), nodes


def _nanomuse_ok(out):
    """Output android-a11y-cli dianggap sukses hanya bila eksplisit ok:true."""
    compact = out.replace(" ", "").lower()
    return '"ok":true' in compact or compact.startswith("ok")


def safe_tap_xy(x, y, jitter=6, duration_ms=45):
    if detect_ui_executor() == "none":
        return False
    tx = int(x) + random.randint(-jitter, jitter)
    ty = int(y) + random.randint(-jitter, jitter)
    dur = max(25, int(duration_ms) + random.randint(-12, 20))
    if detect_ui_executor() == "nanomuse":
        # di nanoMuse pakai tool bawaan, bukan `input swipe`
        out = run_cmd(["android-a11y-cli", "tap", "xy", str(tx), str(ty)], timeout=8)
        return _nanomuse_ok(out)
    shell_priv(f"input swipe {tx} {ty} {tx} {ty} {dur}", timeout=5)
    return True


def safe_swipe_xy(x1, y1, x2, y2, duration_ms=260):
    if detect_ui_executor() == "none":
        return False
    if detect_ui_executor() == "nanomuse":
        out = run_cmd(["android-a11y-cli", "gesture", "swipe",
                       str(int(x1)), str(int(y1)), str(int(x2)), str(int(y2))], timeout=10)
        return _nanomuse_ok(out)
    shell_priv(f"input swipe {int(x1)} {int(y1)} {int(x2)} {int(y2)} {int(duration_ms)}", timeout=6)
    return True


if __name__ == "__main__":
    if "--check" in sys.argv:
        print(json.dumps(env_status(), indent=2))
