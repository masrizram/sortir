#!/bin/sh
# sortir-stop — berhenti bekerja. Portable (POSIX sh).
REPO_DIR="$(cd "$(dirname "$0")/.." && pwd)"
DATA_DIR="$REPO_DIR/data"

# hapus RUNNING dulu supaya watchdog berhenti sendiri
rm -f "$DATA_DIR/RUNNING"
sleep 2
pkill -f "android/watchdog.py" 2>/dev/null
pkill -f "android/watcher.py" 2>/dev/null
rm -f "$DATA_DIR/watcher.pid"
command -v termux-wake-unlock >/dev/null 2>&1 && termux-wake-unlock 2>/dev/null

echo "Sortir dihentikan. Pemantau order mati, wake-lock dilepas."