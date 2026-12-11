#!/usr/bin/env python3
"""preflight.py — cek prasyarat sebelum bekerja.

Menjawab kekurangan #2: `start` dulu jalan diam-diam walau pembaca
notifikasi sebenarnya mati. Sekarang `start` memanggil ini dulu dan
BERHENTI dengan pesan jelas kalau ada yang belum siap.

Exit code: 0 = siap, 1 = ada masalah yang harus dibereskan pengguna.
"""
import json
import os
import shutil
import subprocess
import sys

BASE = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")


def _run(cmd, t=10):
    try:
        r = subprocess.run(cmd, capture_output=True, text=True, timeout=t)
        return r.stdout or ""
    except Exception:
        return ""


def _has(b):
    return shutil.which(b) is not None


def cek():
    """Kembalikan (boleh_jalan: bool, daftar_masalah, daftar_info)."""
    masalah, info = [], []

    # 1) pembaca notifikasi
    if _has("android-notification"):
        out = _run(["android-notification", "list", "--max", "1", "--compact"])
        info.append("notifikasi: nanoMuse (siap)")
        if out.find("{") < 0:
            masalah.append("Izin Notification Access belum aktif — "
                           "pengaturan: Settings > Permissions > Notification Access")
        elif '"count": 0' in out.replace(" ", "") or '"total_active": 0' in out.replace(" ", ""):
            info.append("peringatan: tidak ada notifikasi aktif sama sekali "
                        "(bisa normal, tapi cek izin Notifikasi)")
    elif _has("termux-notification-list"):
        info.append("notifikasi: Termux:API")
    else:
        masalah.append("tidak ada pembaca notifikasi. Pasang Termux:API + "
                       "beri izin Notification Access.")

    # 2) lokasi
    if _has("android-location"):
        out = _run(["android-location", "current", "--compact"])
        if '"latitude"' in out:
            info.append("lokasi: GPS siap")
        else:
            masalah.append("lokasi GPS tidak terbaca — aktifkan izin Lokasi")
    elif _has("termux-location"):
        info.append("lokasi: Termux:API")
    else:
        masalah.append("tidak ada pembaca lokasi. Pasang Termux:API atau pakai nanoMuse.")

    # 3) lapisan UI
    ui = "none"
    if _has("android-a11y-cli"):
        out = _run(["android-a11y-cli", "service", "ping"])
        if "running" in out.lower():
            ui = "nanomuse/a11y"
            info.append("baca layar: aksesibilitas aktif")
        else:
            masalah.append("aksesibilitas nanoMuse mati — "
                           "Settings > Accessibility > nanoMuse")
    elif _has("rish"):
        ui = "shizuku"
        info.append("baca layar: Shizuku")
    elif _has("adb"):
        out = _run(["adb", "get-state"]).strip()
        if out == "device":
            ui = "adb"
            info.append("baca layar: ADB")
        else:
            info.append("ADB ada tapi tidak terhubung (baca layar terbatas)")
    else:
        info.append("baca layar: tidak tersedia (hanya filter via notifikasi)")

    # 4) baterai (hanya Termux)
    if _has("termux-battery-status"):
        info.append("wake-lock: Termux tersedia")
    elif _has("termux-wake-lock"):
        info.append("wake-lock: Termux tersedia")
    else:
        info.append("wake-lock: tidak ada (nanoMuse: tidak diperlukan)")

    return (len(masalah) == 0), masalah, info


def main():
    ok, masalah, info = cek()
    print("=== PRASYARAT ===")
    for i in info:
        print("  [i] " + i)
    if masalah:
        print("\n=== MASALAH (harus dibereskan) ===")
        for m in masalah:
            print("  [!] " + m)
        print("\nSORTIR TIDAK DIMULAI sampai masalah di atas dibereskan.")
        return 1
    print("\nSemua prasyarat siap.")
    return 0


if __name__ == "__main__":
    sys.exit(main())