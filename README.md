# Sortir — Filter Order Otomatis Multi-Aplikasi Driver (Android Termux)

Sistem sortir order otomatis untuk driver online (**Lalamove, GoPartner/Gojek, Grab Driver, Maxim**) yang menghitung laba bersih riil berdasarkan konsumsi BBM & biaya perawatan kendaraan (default: **Toyota Veloz 1.5 — Rp1.433/km**).

## Alur Pemakaian di Termux

### 1. Clone & Install (Cukup 1 Kali)
```bash
git clone <URL_REPO_ANDA> sortir
cd sortir
bash install.sh
```

### 2. Mulai Bekerja
Cukup ketik perintah berikut di Termux dari folder mana saja:
```bash
start
```
Sistem akan otomatis:
- Mengaktifkan `termux-wake-lock` agar CPU tidak tidur saat layar mati.
- Membuka **4 aplikasi driver** sekaligus (Lalamove, GoPartner/Gojek, Grab Driver, Maxim).
- Menjalankan mesin sortir otomatis di *background* dan mengirim notifikasi prioritas (`TAKE` / `REJECT`) setiap kali ada order masuk.

### 3. Berhenti Bekerja
Cukup ketik:
```bash
stop
```
Sistem akan menghentikan pemantau order dan melepas `wake-lock` agar baterai kembali hemat.

---

## Fitur Opsional
- **Auto-Open Layar Order:** `touch data/AUTO_OPEN` (otomatis membuka aplikasi saat notifikasi order masuk).
- **Auto-Tap Order Menguntungkan (butuh ADB Wireless / Shizuku / Root):** `touch data/AUTO_TAP` (dilindungi 5 lapis pengaman anti salah tekan).
- **Cek Manual via CLI:** `python3 cli.py 3.9 18.9 78541 --goods`
- **Cek via Telegram Bot (iPhone/Android):** jalankan `TELEGRAM_BOT_TOKEN=xxx TELEGRAM_ALLOWED_USERS=id_anda python3 bot/telegram_bot.py`
- **Uji Perangkat Nyata:** `python3 tests/uji_nyata.py` (buka tiap app driver & pastikan layarnya terbaca)
- **Safe-Tap Manual:** `python3 android/safe_tap.py` (dry-run) / `--tap` (tekan sungguhan) / `--calibrate` (rekam posisi tombol)

## Lisensi

MIT — lihat [LICENSE](LICENSE). Kontribusi dipersilakan, terutama penambahan koordinat kecamatan di luar Jabodetabek.

## Konfigurasi Per-Driver (folder `data/`)

| File | Isi | Fungsi |
|------|-----|--------|
| `data/VEHICLE` | satu baris kode kendaraan, mis. `beat_motor` | Kendaraan aktif (lihat daftar: `python3 cli.py --vehicles`) |
| `data/rules.json` | JSON override aturan, mis. `{"min_dropoff_goods": 7.0, "city_speed_kmh": 25.0}` | Sesuaikan aturan sortir dengan daerah/tarif setempat |
| `data/ENABLED_APPS` | tag dipisah koma, mis. `lalamove,gojek` | Ditulis otomatis oleh `start` sesuai aplikasi yang terdeteksi terpasang; boleh diedit manual |
| `data/AUTO_OPEN` / `data/AUTO_TAP` | file kosong (buat dengan `touch`) | Aktifkan buka-otomatis / tap-otomatis |

## Batasan yang Diketahui (baca sebelum pakai)

- **Cakupan wilayah:** database kecamatan bawaan mencakup Jabodetabek + Bogor/Tangerang/Bekasi. Wilayah lain → notifikasi "MANUAL CHECK". Tambahkan koordinat di `core/districts.py` (PR dipersilakan).
- **Aturan bawaan** dityetel untuk Jabodetabek (kecepatan kota 30 km/jam, tarif 2024). Driver di luar wilayah itu sebaiknya menyetel `data/rules.json` sendiri.
- **Deteksi aplikasi terpasang & buka-otomatis** butuh akses root atau ADB. Tanpa itu, `start` tetap memantau keempat aplikasi (yang tidak terpasang tidak akan mengirim notifikasi — aman).
- **Auto-Tap** diuji di layar uji sintetis; tata letak tombol tiap versi aplikasi bisa berubah. Mulai dengan `AUTO_OPEN` (tap manual) dulu, gunakan `AUTO_TAP` setelah yakin, dan kalibrasi posisi tombol via `data/calibration.json` bila perlu.
- **Keamanan bot Telegram:** wajib set `TELEGRAM_ALLOWED_USERS` — tanpa itu bot menolak semua user.
