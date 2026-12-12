#!/usr/bin/env python3
import os
import sys
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), ".."))
from core.engine import evaluate_order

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

class UAT(unittest.TestCase):
    def test_realistic_order_cases(self):
        for label, kind, pickup, dropoff, fare, expected in CASES:
            with self.subTest(label=label):
                result = evaluate_order(pickup, dropoff, fare, kind)
                self.assertEqual("TAKE" if result["take"] else "REJECT", expected)

if __name__ == "__main__":
    unittest.main(verbosity=2)
