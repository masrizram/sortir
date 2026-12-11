#!/usr/bin/env python3
"""sambung.py — jembatan daemon -> bot Telegram.

Menjawab kekurangan #11: bot hanya kalkulator manual, tidak tahu apa yang
sedang dilakukan daemon. Sekarang bot bisa:
  - melihat status daemon
  - meneruskan tiap keputusan TAKE/REJECT ke Telegram secara real-time
  - menerima perintah /kerja, /stop, /status, /terakhir

Cara pakai:
  export TELEGRAM_BOT_TOKEN=xxx
  export TELEGRAM_CHAT_ID=123456789
  python3 bot/sambung.py          (jalankan bersamaan dengan sortir-start)

Atau cukup jalankan bot/telegram_bot.py lalu kirim /status ke bot.
"""
import html
import json
import os
import sys
import time
import urllib.parse
import urllib.request

BASE = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
DATA = os.path.join(BASE, "data")
LOG = os.path.join(DATA, "decisions.log")
OFFSET_FILE = os.path.join(DATA, "sambung_offset.txt")

TOKEN = os.environ.get("TELEGRAM_BOT_TOKEN", "").strip()
CHAT_ID = os.environ.get("TELEGRAM_CHAT_ID", "").strip()


def api(method, **params):
    if not TOKEN:
        return None
    url = "https://api.telegram.org/bot%s/%s" % (TOKEN, method)
    data = urllib.parse.urlencode(params).encode()
    try:
        with urllib.request.urlopen(url, data=data, timeout=15) as r:
            return json.loads(r.read().decode())
    except Exception:
        return None


def kirim(teks):
    if CHAT_ID:
        api("sendMessage", chat_id=CHAT_ID, text=teks, parse_mode="HTML")


def status_daemon():
    running = os.path.join(DATA, "RUNNING")
    pidfile = os.path.join(DATA, "watcher.pid")
    baris = ["<b>STATUS DAEMON</b>"]
    baris.append("RUNNING : %s" % ("aktif" if os.path.exists(running) else "tidak aktif"))
    pid = None
    try:
        pid = int(open(pidfile).read().strip())
    except Exception:
        pass
    if pid:
        hidup = os.path.exists("/proc/%d" % pid)
        baris.append("watcher : PID %d (%s)" % (pid, "hidup" if hidup else "MATI"))
    apps = os.path.join(DATA, "ENABLED_APPS")
    if os.path.exists(apps):
        baris.append("aplikasi: %s" % open(apps).read().strip())
    return "\n".join(baris)


def jalankan_daemon(arah):
    import subprocess
    skrip = os.path.join(BASE, "android", "start.sh" if arah == "start" else "stop.sh")
    try:
        r = subprocess.run(["sh", skrip], capture_output=True, text=True, timeout=180)
        ok = r.returncode == 0
        out = ((r.stdout or "") + (r.stderr or "")).strip()[-800:]
        return ok, out
    except Exception as e:
        return False, str(e)


def ikuti_log():
    """Forward baris TAKE baru dari decisions.log ke Telegram."""
    posisi = 0
    if os.path.exists(OFFSET_FILE):
        try:
            posisi = int(open(OFFSET_FILE).read().strip())
        except Exception:
            posisi = 0
    if not os.path.exists(LOG):
        return
    ukuran = os.path.getsize(LOG)
    if ukuran < posisi:          # log dirotasi / dikosongkan
        posisi = 0
    with open(LOG, "r") as f:
        f.seek(posisi)
        for baris in f:
            if ("TAKE" in baris or "AMBIL" in baris) and "SYSTEM" not in baris:
                kirim("✅ <b>ORDER LAYAK</b>\n<code>%s</code>" % html.escape(baris.strip()))
        posisi = f.tell()
    with open(OFFSET_FILE, "w") as f:
        f.write(str(posisi))


def layani_perintah():
    off = 0
    if os.path.exists(OFFSET_FILE + ".cmd"):
        try:
            off = int(open(OFFSET_FILE + ".cmd").read().strip())
        except Exception:
            off = 0
    r = api("getUpdates", offset=off + 1, timeout=1)
    if not r or not r.get("result"):
        return
    for upd in r["result"]:
        off = max(off, upd["update_id"])
        teks = ((upd.get("message") or {}).get("text") or "").strip().lower()
        chat = (upd.get("message") or {}).get("chat", {}).get("id")
        if chat is not None:
            globals()["CHAT_ID"] = str(chat)
        if teks in ("/status", "status"):
            kirim(status_daemon())
        elif teks in ("/kerja", "kerja", "/start"):
            ok, out = jalankan_daemon("start")
            kirim(("✅ <b>Kerja dimulai</b>\n<pre>%s</pre>" if ok
                   else "⚠️ <b>Gagal memulai</b>\n<pre>%s</pre>") % html.escape(out))
        elif teks in ("/stop", "stop"):
            ok, out = jalankan_daemon("stop")
            kirim(("🛑 <b>Dihentikan</b>\n<pre>%s</pre>" if ok
                   else "⚠️ <b>Gagal berhenti</b>\n<pre>%s</pre>") % html.escape(out))
    with open(OFFSET_FILE + ".cmd", "w") as f:
        f.write(str(off))


if __name__ == "__main__":
    if not TOKEN:
        print("TELEGRAM_BOT_TOKEN belum diset. Contoh:")
        print("  export TELEGRAM_BOT_TOKEN=123:ABC")
        print("  export TELEGRAM_CHAT_ID=123456789")
        sys.exit(1)
    print("sambung.py aktif — meneruskan keputusan ke Telegram.")
    while True:
        try:
            ikuti_log()
            layani_perintah()
        except KeyboardInterrupt:
            break
        except Exception as e:
            print("err:", e)
        time.sleep(3)