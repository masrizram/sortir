#!/bin/sh
# start.sh — PORTABLE (POSIX sh). Sebelumnya memakai path bash Termux
# sehingga gagal di nanoMuse. Sekarang jalan di Termux maupun nanoMuse.
REPO_DIR="$(cd "$(dirname "$0")/.." && pwd)"
DATA_DIR="$REPO_DIR/data"
mkdir -p "$DATA_DIR"

# wake-lock hanya ada di Termux
command -v termux-wake-lock >/dev/null 2>&1 && termux-wake-lock 2>/dev/null
touch "$DATA_DIR/RUNNING"

# ---------- daftar app yang dipantau ----------
# Watcher memakai tag (lalamove/gojek/grab/maxim). File tidak ditimpa bila
# sudah ada, supaya daftar pilihan manual pengguna tetap dipertahankan.
if [ ! -f "$DATA_DIR/ENABLED_APPS" ]; then
  printf '%s' "lalamove,gojek,grab,maxim" > "$DATA_DIR/ENABLED_APPS"
fi
ENABLED="$(cat "$DATA_DIR/ENABLED_APPS")"

echo "App dipantau: $ENABLED"

# ---------- buka aplikasi driver ----------
# nanoMuse: android-open tersedia. Termux: am/monkey bila ada. Tanpa keduanya:
# lewati (watcher tetap membaca notifikasi app yang sudah kamu buka sendiri).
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

if command -v android-open >/dev/null 2>&1 || command -v am >/dev/null 2>&1; then
  echo "Membuka aplikasi driver..."
  for pkg in com.lalamove.global.driver.sea com.gojek.partner \
             com.grabtaxi.driver2 com.taxsee.driver; do
    open_app "$pkg"
    sleep 1
  done
else
  echo "Tidak ada cara membuka app di perangkat ini — buka manual 4 aplikasi."
fi

# ---------- jalankan watcher ----------
ALREADY_RUNNING=0
if command -v pgrep >/dev/null 2>&1; then
  pgrep -f "android/watcher.py" >/dev/null 2>&1 && ALREADY_RUNNING=1
fi
if [ "$ALREADY_RUNNING" -eq 0 ]; then
  nohup sh -c '
    while [ -f "'"$DATA_DIR"'/RUNNING" ]; do
      python3 "'"$REPO_DIR"'/android/watcher.py" >> "'"$DATA_DIR"'/watcher.out" 2>&1
      [ -f "'"$DATA_DIR"'/RUNNING" ] && sleep 2
    done
  ' >/dev/null 2>&1 &
  sleep 2
fi

command -v termux-notification >/dev/null 2>&1 && \
  termux-notification --id sortir-status --title "Sortir AKTIF" \
    --content "Mesin sortir berjalan. Ketik stop untuk berhenti." 2>/dev/null

echo "[OK] sortir otomatis aktif."
echo "Ketik 'stop' / sh android/stop.sh untuk berhenti."