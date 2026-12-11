#!/data/data/com.termux/files/usr/bin/bash
set -e

REPO_DIR="$(cd "$(dirname "$0")" && pwd)"
mkdir -p "$REPO_DIR/data"

echo "[1/3] Memasang dependensi Python & Termux-API..."
pkg update -y >/dev/null 2>&1 || true
pkg install -y python termux-api >/dev/null 2>&1 || true

echo "[2/3] Mengatur izin eksekusi skrip..."
chmod +x "$REPO_DIR/android/start.sh"          "$REPO_DIR/android/stop.sh"          "$REPO_DIR/android/watcher.py"          "$REPO_DIR/android/safe_tap.py"          "$REPO_DIR/android/bridge.py"          "$REPO_DIR/cli.py"

echo "[3/3] Mendaftarkan perintah global 'start' dan 'stop'..."
if [ -n "$PREFIX" ] && [ -d "$PREFIX/bin" ]; then
  ln -sf "$REPO_DIR/android/start.sh" "$PREFIX/bin/start"
  ln -sf "$REPO_DIR/android/stop.sh" "$PREFIX/bin/stop"
  echo "[OK] Instalasi selesai! Ketik 'start' untuk mulai bekerja, dan 'stop' untuk berhenti."
else
  echo "[OK] Izin skrip diatur. Jalankan: sh android/start.sh atau sh android/stop.sh"
fi
