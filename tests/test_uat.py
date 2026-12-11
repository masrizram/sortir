#!/usr/bin/env python3
import sys
import os

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "core"))
from engine import evaluate_order

CASES = [
    ("Lalamove Jagakarsa>PasarMinggu", "goods", 9.7, 6.8, 34952, "REJECT"),
    ("Lalamove Cimanggis>Pamulang", "goods", 3.9, 18.9, 78541, "TAKE"),
    ("Lalamove Cimanggis>Jonggol", "goods", 3.9, 30.4, 92082, "TAKE"),
    ("Lalamove Tapos>Kramatjati", "goods", 4.2, 19.7, 81200, "TAKE"),
    ("Lalamove Cimanggis>Kalideres", "goods", 3.9, 40.3, 69700, "REJECT"),
    ("Lalamove Sukmajaya>PancoranMas", "goods", 2.3, 3.2, 30287, "TAKE"),
    ("GoCar Merapi>KotaWisata", "passenger", 18.2, 12.5, 52000, "REJECT"),
    ("Maxim Rp18.000 dekat", "passenger", 3.0, 3.6, 18000, "REJECT"),
    ("Maxim Rp70.900 Senayan", "passenger", 30.0, 12.0, 70900, "REJECT"),
    ("Grab sintetis 45rb", "passenger", 3.0, 10.0, 45000, "TAKE"),
    ("Bantargebang>BekasiUtara", "goods", 21.1, 21.7, 37610, "REJECT"),
    ("Ciputat>Menteng 82rb", "goods", 19.3, 21.1, 82986, "REJECT"),
    ("Sawangan>Pondokmelati 92rb", "goods", 12.5, 13.4, 92491, "TAKE"),
]


def main():
    passed = failed = 0
    print(f"{'#':>2} {'case':34} {'fare':>8} {'pick':>5} {'drop':>5} {'profit':>9} {'actual':7} {'expect':7}")
    for i, (label, order_type, p_km, d_km, fare, expected) in enumerate(CASES, 1):
        res = evaluate_order(p_km, d_km, fare, order_type)
        actual = "TAKE" if res["take"] else "REJECT"
        ok = actual == expected
        passed += ok
        failed += not ok
        print(f"{i:>2} {label:34} {fare:>8,} {p_km:>5.1f} {d_km:>5.1f} {res['profit']:>9,.0f} "
              f"{actual:7} {expected:7} {'OK' if ok else 'FAIL'}")
    print(f"\n{'ALL PASSED' if failed == 0 else 'FAILED'}: {passed}/{len(CASES)}")
    return 0 if failed == 0 else 1


if __name__ == "__main__":
    sys.exit(main())
