#!/usr/bin/env python3
"""lock.py — mutex global untuk siklus BUKA -> BACA -> TEKAN.

Menjawab kekurangan #6: dua aplikasi membunyikan order dalam selisih 1-2 detik,
AUTO_OPEN dari aplikasi kedua bisa menimpa layar tepat sebelum AUTO_TAP
menekan tombol pada aplikasi pertama.

Aturan: satu proses saja boleh berada di dalam siklus ini pada satu waktu.
Kalau izin tidak didapat dalam batas waktu, langkah itu DIBATALKAN —
lebih baik kehilangan satu order daripada salah tekan.

Dipakai sebagai context manager:
    with Lock(timeout=5) as ok:
        if not ok:
            return            # ada proses lain; jangan sentuh layar
        ...
"""
import os
import time

BASE = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
DATA = os.path.join(BASE, "data")
LOCKFILE = os.path.join(DATA, "sortir.lock")
STALE_SEC = 20.0      # lock dianggap basi bila lebih tua dari ini


class Lock:
    def __init__(self, timeout=5.0, stale=STALE_SEC):
        self.timeout = timeout
        self.stale = stale
        self.held = False

    def __enter__(self):
        os.makedirs(DATA, exist_ok=True)
        akhir = time.time() + self.timeout
        while time.time() < akhir:
            try:
                fd = os.open(LOCKFILE, os.O_CREAT | os.O_EXCL | os.O_WRONLY)
                os.write(fd, str(os.getpid()).encode())
                os.close(fd)
                self.held = True
                return True
            except FileExistsError:
                # lock basi (proses mati tanpa sempat menghapus) -> reklaim
                try:
                    umur = time.time() - os.path.getmtime(LOCKFILE)
                    if umur > self.stale:
                        os.remove(LOCKFILE)
                        continue
                except Exception:
                    pass
                time.sleep(0.15)
            except Exception:
                time.sleep(0.15)
        return False

    def __exit__(self, *a):
        if self.held:
            try:
                os.remove(LOCKFILE)
            except Exception:
                pass
            self.held = False
        return False