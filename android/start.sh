#!/bin/sh
# sortir-start — mulai bekerja. Portable (POSIX sh), jalan di Termux & nanoMuse.
#
# Perbaikan dari versi sebelumnya:
#   - nama perintah tidak lagi 'start' (rawan bentrok) -> gunakan `sortir start`
#   - memanggil preflight: berhenti dengan pesan jelas kalau izin belum siap
#   - membuka aplikasi SATU PER SATU lalu berhenti sejenak, bukan menumpuk
#     4 aplikasi sekaligus (yang membuat 3 di antaranya langsung cached)
#   - menjalankan watchdog, bukan watcher langsung (auto-restart)
REPO_DIR="$(cd "$(dirname "$0")/.." && pwd)"
DATA_DIR="$REPO_DIR/data"
mkdir -p "$DATA_DIR"

PY=python3
command -v python3 >/dev/null 2>&1 || PY=python

# ---------- 1. prasyarat ----------
if ! $PY "$REPO_DIR/android/preflight.py"; then
  echo ""
  echo "Perintah dihentikan. Bereskan masalah di atas lalu jalankan lagi."
  exit 1
fi

# wake-lock hanya ada di Termux
command -v termux-wake-lock >/dev/null 2>&1 && termux-wake-lock 2>/dev/null

# ---------- 2. daftar aplikasi ----------
ENABLED="lalamove,gojek,grab,maxim"
if [ -f "$DATA_DIR/ENABLED_APPS" ]; then
  ENABLED="$(cat "$DATA_DIR/ENABLED_APPS")"
fi
printf '%s' "$ENABLED" > "$DATA_DIR/ENABLED_APPS"
echo "Aplikasi dipantau: $ENABLED"

# ---------- 3. buka aplikasi satu per satu ----------
open_app() {
  pkg="$1"
  if command -v android-open >/dev/null 2>&1; then
    android-open "intent:#Intent;action=android.intent.action.MAIN;category=android.intent.category.LAUNCHER;package=$pkg;end" >/dev/null 2>&1
  elif command -v am >/dev/null 2>&1; then
    am start -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -p "$pkg" >/dev/null 2>&1
  elif command -v monkey >/dev/null 2>&1; then
    monkey -p "$pkg" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
  fi
}

if [ -f "$DATA_DIR/AUTO_OPEN_APPS" ]; then
  echo "Membuka aplikasi driver satu per satu..."
  for pkg in com.lalamove.global.driver.sea com.gojek.partner \
             com.grabtaxi.driver2 com.taxsee.driver; do
    echo "  - $pkg"
    open_app "$pkg"
    sleep 3
  done
else
  echo "(buka aplikasi driver manual; aktifkan otomatis dengan: touch data/AUTO_OPEN_APPS)"
fi

# ---------- 4. jalankan watchdog ----------
if [ -f "$DATA_DIR/watchdog.pid" ]; then
  kill "$(cat "$DATA_DIR/watchdog.pid")" 2>/dev/null || true
  rm -f "$DATA_DIR/watchdog.pid"
fi
if [ -f "$DATA_DIR/watcher.pid" ]; then
  kill "$(cat "$DATA_DIR/watcher.pid")" 2>/dev/null || true
  rm -f "$DATA_DIR/watcher.pid"
fi
: > "$DATA_DIR/RUNNING"
nohup $PY "$REPO_DIR/android/watchdog.py" >> "$DATA_DIR/watchdog.out" 2>&1 &
WD_PID=$!
printf '%s' "$WD_PID" > "$DATA_DIR/watchdog.pid"
sleep 3

if [ -f "$DATA_DIR/watcher.pid" ]; then
  echo "[OK] Sortir aktif (watchdog + watcher)."
else
  echo "[!] Watchdog tidak menulis PID. Periksa $DATA_DIR/watchdog.out"
  exit 1
fi
echo "Status: $PY $REPO_DIR/cli.py --status"
echo "Berhenti: sortir stop"