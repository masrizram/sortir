# Sortir — Filter Order Otomatis Multi-Aplikasi Driver

Menghitung **untung atau rugi** sebuah order (Lalamove, Gojek, Grab, Maxim)
**sebelum** kamu menerimanya. Argo per km tidak membayar jarak jemput —
untuk mobil, jarak jemput + BBM + servis bisa menghabiskan seluruh argo.

Default kendaraan: **Toyota Veloz 1.5 (2015) — biaya jalan Rp1.433/km**.

## Bukti nyata (diuji di HP, bukan teori)

| Order | Tarif terlihat | Laba sebenarnya | Putusan |
|---|---|---|---|
| GoCar 18,2 km jemput + 18,2 km hantar | Rp52.000 | **−Rp4.333** | TOLAK |
| Lalamove Cimanggis → Kalideres (40 km) | Rp69.700 | **+Rp825** | TOLAK |
| Lalamove Cimanggis → Pamulang | Rp78.541 | **+Rp39.578** | AMBIL |
| Lalamove Cipayung → Sukmajaya | Rp63.200 | **−Rp6.000** | TOLAK |

---

## 1. Pasang

```bash
git clone https://github.com/masrizram/sortir
cd sortir
sh install.sh
```

Setelah itu tersedia perintah **`sortir`** (bukan `start`/`stop` yang rawan
bentrok dengan alias shell lain):

```bash
sortir check     # cek izin & prasyarat
sortir start     # mulai bekerja
sortir status    # lihat daemon, PID, keputusan terakhir
sortir stop      # berhenti
```

Kalau `sortir` tidak masuk PATH, jalankan langsung: `sh android/start.sh`.

## 2. Syarat izin (dicek otomatis oleh `sortir check`)

| Kebutuhan | Di nanoMuse | Di Termux |
|---|---|---|
| Baca notifikasi | izin Notification Access | Termux:API + izin Notification Access |
| Lokasi | izin Lokasi | Termux:API + izin Lokasi |
| Baca layar (opsional) | Accessibility nanoMuse | Shizuku/root/adb |
| Baterai | tidak perlu | matikan Battery Optimization |

`sortir start` **berhenti dengan pesan jelas** kalau salah satu belum siap —
tidak lagi jalan diam-diam tanpa memantau apa pun.

## 3. Struktur

```
sortir/
├── cli.py            kalkulator + `--status`
├── core/             engine hitung (portable, tanpa Android)
│   ├── engine.py     laba, putusan, parser layar
│   ├── vehicles.py   profil kendaraan
│   └── districts.py  koordinat kecamatan Jabodetabek
├── android/          lapisan OS (nanoMuse / Termux)
│   ├── preflight.py  cek izin sebelum start
│   ├── start.sh      mulai (POSIX sh)
│   ├── stop.sh       berhenti
│   ├── watchdog.py   auto-restart watcher
│   ├── watcher.py    daemon pemantau
│   ├── lock.py       mutex anti salah-tekan
│   ├── bridge.py     jembatan ke Android
│   └── safe_tap.py   tap aman (EKSPERIMENTAL)
├── bot/
│   ├── telegram_bot.py  bot kalkulator
│   └── sambung.py       jembatan daemon -> Telegram
├── tests/
│   ├── test_uat.py      13 kasus order nyata
│   ├── test_full_e2e.py 6 tes alur
│   └── uji_nyata.py     buka-tiap-app di HP
└── data/             konfigurasi & log (tidak di-commit)
```

## 4. Konfigurasi

| File | Fungsi | Contoh |
|---|---|---|
| `data/VEHICLE` | kendaraan aktif | lihat `data/VEHICLE.example` |
| `data/ENABLED_APPS` | aplikasi dipantau | `lalamove,gojek,grab,maxim` |
| `data/rules.json` | ubah aturan | lihat `data/rules.example.json` |
| `data/AUTO_OPEN_APPS` | buka app otomatis saat start | `touch data/AUTO_OPEN_APPS` |
| `data/AUTO_TAP` | **eksperimental** — jangan dipakai sebelum `safe_tap.py` dikalibrasi | |

## 5. Bot Telegram (memantau dari HP lain)

```bash
export TELEGRAM_BOT_TOKEN=123456789:ABCdef...
export TELEGRAM_CHAT_ID=123456789
python3 bot/sambung.py
```

Perintah di bot: `/kerja`, `/stop`, `/status`, `/terakhir`.
Setiap keputusan **TAKE** diteruskan otomatis (tanpa dobel).

## 6. Ganti kendaraan

Edit `core/vehicles.py`, atau pilih saat menghitung:

```bash
python3 cli.py --vehicles
python3 cli.py --vehicle brio_2018 3.9 18.9 78541 --goods
```

Profil tersedia: Veloz 2015, Avanza 2012, Ertiga 2019, Brio 2018,
Xpander 2021, BeAT (motor).

## 7. Batasan yang harus diketahui (jujur)

1. **Jarak dihitung lurus × 1,3** → error ±15–20% (±Rp4.000/order).
2. **Kecepatan statis 30 km/jam** → kalau macet, laba/jam turun ~33%.
3. **Koordinat kecamatan = pusat kecamatan** → bisa meleset 1–3 km.
4. **Gojek & Grab tidak menampilkan jarak hantar** → diestimasi dari tarif.
5. **Buka otomatis tidak selalu berhasil**: Grab (App Bundle) dan Maxim
   kadang hanya mengangkat task tanpa menampilkan layar. Lalamove & Gojek
   paling andal. Kegagalan **dilaporkan sebagai False**, tidak dipalsukan.
6. **AUTO_TAP berstatus eksperimental.** Butuh kalibrasi:
   `python3 android/safe_tap.py --calibrate` saat layar order tampil.
   Sampai itu dilakukan, jangan aktifkan `data/AUTO_TAP`.
7. **Satu app di depan layar per waktu** — batas Android, bukan batas kode.
8. **Akun**: aplikator melarang otomasi penekanan tombol. Risiko suspend
   ditanggung pengguna.

## 8. Kontribusi

Tes wajib lulus sebelum PR:

```bash
python3 tests/test_uat.py        # 13/13
python3 tests/test_full_e2e.py   # 6/6
python3 tests/uji_nyata.py       # di HP sungguhan
```

## Lisensi

MIT — lihat `LICENSE`.