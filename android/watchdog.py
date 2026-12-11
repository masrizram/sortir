#!/usr/bin/env python3
"""watchdog.py — menjaga daemon watcher tetap hidup.

Menjawab kekurangan #4: dulu kalau proses pemantau mati (Low Memory Killer,
HP restart, atau crash), tidak ada yang tahu dan driver tetap menunggu
order yang tidak akan pernah dinilai.

Watchdog ini:
  - menyalakan ulang watcher bila mati (maks 5 kali per 10 menit)
  - mengirim notifikasi "SORTIR MATI" bila gagal terus
  - berhenti sendiri saat data/RUNNING dihapus (perintah `stop`)
"""
import os
import subprocess
import sys
import time

BASE = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
DATA = os.path.join(BASE, "data")
RUNNING = os.path.join(DATA, "RUNNING")
WATCHER = os.path.join(BASE, "android", "watcher.py")
OUT = os.path.join(DATA, "watcher.out")
PIDFILE = os.path.join(DATA, "watcher.pid")

BATAS_PER_10MENIT = 5


def proses_hidup(pidfile):
    """True kalau PID di pidfile masih hidup DAN benar-benar watcher.

    Catatan uji 2026-12-11: /proc/<pid> bisa menunjuk PID lain yang sudah
    dipakai ulang, dan watcher yang baru di-Popen bisa langsung mati karena
    stdout-nya ikut tertutup saat shell induk selesai. Karena itu tidak cukup
    hanya cek /proc; nama perintahnya pun harus cocok.
    """
    try:
        pid = int(open(pidfile).read().strip())
    except Exception:
        return False
    p = "/proc/%d" % pid
    if not os.path.exists(p):
        return False
    try:
        cmd = open(os.path.join(p, "cmdline"), "rb").read().replace(b"\0", b" ").decode()
    except Exception:
        return False
    return "watcher.py" in cmd


def jalankan_watcher():
    """Jalankan watcher TERLEPAS dari shell pemanggil (detach penuh).

    Wajib: stdin/stdout/stderr ke devnull dan start_new_session, supaya
    proses tidak ikut mati saat shell `start` selesai.
    """
    f = open(OUT, "ab")
    return subprocess.Popen(
        ["python3", WATCHER],
        stdin=subprocess.DEVNULL, stdout=f, stderr=f,
        start_new_session=True, cwd=BASE,
    )


def notif(judul, isi):
    for cmd in (["android-notification", "send", "--title", judul, "--body", isi],
                ["termux-notification", "--title", judul, "--content", isi]):
        try:
            subprocess.run(cmd, capture_output=True, timeout=10)
            return
        except Exception:
            continue


def catat(msg):
    os.makedirs(DATA, exist_ok=True)
    with open(os.path.join(DATA, "watchdog.log"), "a") as f:
        f.write("%s %s\n" % (time.strftime("%Y-%m-%d %H:%M:%S"), msg))


def main():
    os.makedirs(DATA, exist_ok=True)
    riwayat = []          # waktu restart terakhir
    catat("[WD] started")
    while os.path.exists(RUNNING):
        if not proses_hidup(PIDFILE):
            sekarang = time.time()
            riwayat = [t for t in riwayat if sekarang - t < 600]

            if len(riwayat) >= BATAS_PER_10MENIT:
                notif("SORTIR BERHENTI",
                      "Watcher mati berulang (>5x/10mnt). Sistem dihentikan. "
                      "Periksa pemeriksaan prasyarat: python3 android/preflight.py")
                catat("[WD] terlalu sering restart -> berhenti")
                try:
                    os.remove(RUNNING)
                except Exception:
                    pass
                break

            p = jalankan_watcher()
            with open(PIDFILE, "w") as f:
                f.write(str(p.pid))
            riwayat.append(sekarang)
            catat("[WD] watcher dinyalakan ulang pid=%d (%d dalam 10mnt)"
                  % (p.pid, len(riwayat)))
            if len(riwayat) >= 2:
                notif("SORTIR DIPULIHKAN",
                      "Pemantau order sempat mati dan sudah dinyalakan ulang otomatis.")
        time.sleep(10)
    catat("[WD] stopped (RUNNING dihapus)")
    try:
        os.remove(PIDFILE)
    except Exception:
        pass


if __name__ == "__main__":
    main()