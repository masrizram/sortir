#!/bin/sh
# sortir-stop — berhenti bekerja. Portable (POSIX sh).
REPO_DIR="$(cd "$(dirname "$0")/.." && pwd)"
DATA_DIR="$REPO_DIR/data"

# hapus RUNNING dulu supaya watchdog berhenti sendiri
rm -f "$DATA_DIR/RUNNING"
sleep 2
if [ -f "$DATA_DIR/watchdog.pid" ]; then
  kill "$(cat "$DATA_DIR/watchdog.pid")" 2>/dev/null || true
  rm -f "$DATA_DIR/watchdog.pid"
fi
if [ -f "$DATA_DIR/watcher.pid" ]; then
  kill "$(cat "$DATA_DIR/watcher.pid")" 2>/dev/null || true
  rm -f "$DATA_DIR/watcher.pid"
fi
command -v termux-wake-unlock >/dev/null 2>&1 && termux-wake-unlock 2>/dev/null

echo "Sortir dihentikan. Pemantau order mati, wake-lock dilepas."