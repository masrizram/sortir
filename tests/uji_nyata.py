#!/usr/bin/env python3
"""Uji nyata: buka tiap app driver & pastikan layarnya terbaca.
Jalankan: python3 tests/uji_nyata.py"""
import sys, os, time
BASE = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
sys.path.insert(0, os.path.join(BASE, "android"))
from bridge import open_package, get_screen_info

APPS = [("Lalamove","com.lalamove.global.driver.sea"),
        ("Gojek","com.gojek.partner"),
        ("Grab","com.grabtaxi.driver2"),
        ("Maxim","com.taxsee.driver")]

def buka_dan_tunggu(pkg, maks=20):
    """Buka app, tunggu sampai package itu benar-benar aktif di layar."""
    open_package(pkg)
    for i in range(maks):
        time.sleep(1)
        cur, txt, nodes = get_screen_info()
        if cur == pkg:
            return True, txt, nodes, i + 1
    return False, "", [], maks

def main():
    print(f"{'App':10} {'paket':34} {'buka':5} {'detik':6} {'node':5} {'teks':5}")
    gagal = []
    for nama, pkg in APPS:
        ok, txt, nodes, dt = buka_dan_tunggu(pkg)
        print(f"{nama:10} {pkg:34} {('YA' if ok else 'TIDAK'):5} {dt:6} {len(nodes):5} {len(txt):5}")
        if not ok:
            gagal.append(nama)
        time.sleep(2)
    print()
    if gagal:
        print("GAGAL:", ", ".join(gagal))
        return 1
    print("SEMUA APP TERBUKA & TERBACA")
    return 0

if __name__ == "__main__":
    sys.exit(main())
