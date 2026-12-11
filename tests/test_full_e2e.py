#!/usr/bin/env python3
import os
import sys
import subprocess
import tempfile
import unittest
from unittest.mock import patch

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
sys.path.insert(0, os.path.join(ROOT, "core"))
sys.path.insert(0, os.path.join(ROOT, "android"))
sys.path.insert(0, os.path.join(ROOT, "bot"))

import engine
import safe_tap
import watcher
import telegram_bot


class TestFullSystemE2E(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.data_dir = self.tmp.name

        watcher.DATA_DIR = self.data_dir
        watcher.SEEN_FILE = os.path.join(self.data_dir, "seen.json")
        watcher.LOG_FILE = os.path.join(self.data_dir, "decisions.log")
        watcher.AUTO_OPEN_FLAG = os.path.join(self.data_dir, "AUTO_OPEN")
        watcher.AUTO_TAP_FLAG = os.path.join(self.data_dir, "AUTO_TAP")

        safe_tap.DATA = self.data_dir
        safe_tap.CALIBRATION_FILE = os.path.join(self.data_dir, "calibration.json")
        safe_tap.HISTORY_FILE = os.path.join(self.data_dir, "tap_history.txt")

        telegram_bot.DATA_DIR = self.data_dir
        telegram_bot.STATE_FILE = os.path.join(self.data_dir, "telegram_state.json")

    def tearDown(self):
        self.tmp.cleanup()

    def test_01_core_engine_and_disambiguation(self):
        pos_cimanggis = (-6.3736, 106.8672)
        r_jaktim = engine.evaluate_route(pos_cimanggis, "Cimanggis", "Cipayung Kota Jakarta Timur", 52122, "goods")
        self.assertTrue(r_jaktim["ok"])
        self.assertEqual(r_jaktim["destination"], "cipayung_jaktim")
        self.assertTrue(r_jaktim["take"])

        r_depok = engine.evaluate_route(pos_cimanggis, "Cimanggis", "Cipayung Depok", 52122, "goods")
        self.assertTrue(r_depok["ok"])
        self.assertEqual(r_depok["destination"], "cipayung_depok")

        r_unknown = engine.evaluate_route(pos_cimanggis, "Cimanggis", "KecamatanFiktif", 90000, "goods")
        self.assertFalse(r_unknown["ok"])
        self.assertIn("KecamatanFiktif", r_unknown["missing_districts"])

    def test_02_multi_app_screen_parsers(self):
        gocar = "GoCar\n2.5 km dari lokasi jemput\nTotal pendapatan Rp 48.000\nTerima"
        rg = engine.evaluate_screen(gocar)
        self.assertTrue(rg["ok"] and rg["take"] and rg["estimated_dropoff"])

        grab = "GrabCar\n1.8 km dari titik jemput\nBayar Rp 52.000\nTerima"
        rgr = engine.evaluate_screen(grab)
        self.assertTrue(rgr["ok"] and rgr["take"] and rgr["app"] == "Grab")

        maxim = "Maxim\nOrder #84920\nJarak perjalanan 8.5 km\npenjemputan berada 2.1 km\nRp 42.000\nMinta Order"
        rm = engine.evaluate_screen(maxim)
        self.assertTrue(rm["ok"] and rm["take"] and rm["fare"] == 42000)

        llm = "Lalamove\n~3.1 km dari lokasimu\n14.5 km\nTotal Rp 65.000\nAmbil Order"
        rl = engine.evaluate_screen(llm)
        self.assertTrue(rl["ok"] and rl["take"] and rl["pickup_km"] == 3.1 and rl["dropoff_km"] == 14.5)

    def test_03_safe_tap_5_guards_and_swipe(self):
        valid_screen = "GoCar\n2.0 km dari lokasi jemput\nTotal pendapatan Rp 55.000\nTerima"
        valid_nodes = [{"text": "Terima", "contentDesc": "", "center": {"x": 540, "y": 1950}, "bounds": (100, 1900, 980, 2000)}]

        with patch.object(safe_tap, "get_screen_info", return_value=("com.whatsapp", valid_screen, valid_nodes)):
            res = safe_tap.execute(dry_run=False)
            self.assertFalse(res["ok"])
            self.assertIn("not a driver app", res["reason"])

        bad_nodes = [{"text": "Batalkan Terima", "contentDesc": "", "center": {"x": 540, "y": 1950}, "bounds": None}]
        with patch.object(safe_tap, "get_screen_info", return_value=("com.gojek.partner", valid_screen, bad_nodes)):
            res = safe_tap.execute(dry_run=False)
            self.assertFalse(res["ok"])

        with patch.object(safe_tap, "get_screen_info", return_value=("com.gojek.partner", valid_screen, valid_nodes)), \
             patch.object(safe_tap, "safe_tap_xy", return_value=True) as m_tap:
            first = safe_tap.execute(dry_run=False)
            self.assertTrue(first["ok"])
            m_tap.assert_called_once_with(540, 1950)
            second = safe_tap.execute(dry_run=False)
            self.assertFalse(second["ok"])
            self.assertIn("duplicate", second["reason"])

        llm_screen = "Lalamove\n~2.0 km dari lokasimu\n15.0 km\nTotal Rp 75.000\nGeser untuk mengambil pesanan"
        llm_nodes = [{"text": "Geser untuk mengambil pesanan", "contentDesc": "", "center": {"x": 200, "y": 2100}, "bounds": (80, 2040, 1000, 2160)}]
        with patch.object(safe_tap, "get_screen_info", return_value=("com.lalamove.global.driver.sea", llm_screen, llm_nodes)), \
             patch.object(safe_tap, "safe_swipe_xy", return_value=True) as m_swipe:
            sw = safe_tap.execute(dry_run=False)
            self.assertTrue(sw["ok"])
            self.assertEqual(sw["action"], "swipe")
            m_swipe.assert_called_once_with(200, 2100, 970, 2100)

    def test_04_watcher_batch_dedup_and_hybrid_flow(self):
        pos = (-6.3889, 106.8614)
        seen = {}
        notifs_sent = []
        opened_pkgs = []

        open(watcher.AUTO_OPEN_FLAG, "w").close()

        notifs = [
            {"package": "com.lalamove.global.driver.sea", "title": "[Instant] Cimanggis > Pamulang", "body": "Rp78.541"},
            {"package": "com.lalamove.global.driver.sea", "title": "[Instant] Cimanggis > Pamulang", "body": "Rp78.541"},
            {"package": "com.gojek.partner", "title": "Order GoCar masuk!", "body": "Segera ambil pesanan"},
        ]

        gocar_screen = "GoCar\n2.2 km dari lokasi jemput\nTotal pendapatan Rp 50.000\nTerima"

        with patch.object(watcher, "send_notification", side_effect=lambda t, b, **kw: notifs_sent.append((t, b))), \
             patch.object(watcher, "open_package", side_effect=lambda p, **k: opened_pkgs.append(p)), \
             patch.object(watcher, "get_screen_info", return_value=("com.gojek.partner", gocar_screen, [])):
            watcher.process_batch_once(pos, notifs, {"lalamove", "gojek", "grab", "maxim"}, seen)

        self.assertEqual(len(notifs_sent), 2)
        self.assertEqual(opened_pkgs, ["com.lalamove.global.driver.sea", "com.gojek.partner"])

    def test_05_telegram_bot_and_cli_subprocess(self):
        state = telegram_bot.load_state()
        replies = []
        telegram_bot.ALLOWED_USERS = {42}  # whitelist wajib terisi untuk test
        with patch.object(telegram_bot, "send_reply", side_effect=lambda cid, txt: replies.append(txt)):
            telegram_bot.handle_message({
                "chat": {"id": 1}, "from": {"id": 42},
                "location": {"latitude": -6.3736, "longitude": 106.8672}
            }, state)
            telegram_bot.handle_message({
                "chat": {"id": 1}, "from": {"id": 42},
                "text": "Cimanggis > Pamulang 78541"
            }, state)
            self.assertIn("TAKE ORDER", replies[-1])

            # Whitelist kosong -> semua user ditolak (fix keamanan)
            telegram_bot.ALLOWED_USERS = set()
            n_before = len(replies)
            telegram_bot.handle_message({
                "chat": {"id": 1}, "from": {"id": 666},
                "text": "3.9 18.9 78541 goods"
            }, state)
            self.assertEqual(len(replies), n_before + 1)
            self.assertIn("Unauthorized", replies[-1])

        cli_out = subprocess.run(
            [sys.executable, os.path.join(ROOT, "cli.py"), "--route", "Abadijaya", "Cimanggis", "Pamulang", "78541", "--goods"],
            capture_output=True, text=True
        )
        self.assertEqual(cli_out.returncode, 0)
        self.assertIn("TAKE", cli_out.stdout)

    def test_06_engine_input_validation(self):
        r_neg = engine.evaluate_order(-5, 10, 50000)
        self.assertFalse(r_neg["ok"])
        self.assertIn("negative", r_neg["reason"])

        r_zero = engine.evaluate_order(3.9, 18.9, 0)
        self.assertFalse(r_zero["ok"])

        r_huge = engine.evaluate_order(300, 300, 50000)
        self.assertFalse(r_huge["ok"])

        r_ok = engine.evaluate_order(3.9, 18.9, 78541, "goods")
        self.assertTrue(r_ok["ok"] and r_ok["take"])


if __name__ == "__main__":
    unittest.main(verbosity=2)
