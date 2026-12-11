#!/data/data/com.termux/files/usr/bin/bash
REPO_DIR="$(cd "$(dirname "$(readlink -f "$0")")/.." && pwd)"
DATA_DIR="$REPO_DIR/data"

rm -f "$DATA_DIR/RUNNING"
pkill -f "android/watcher.py" 2>/dev/null || true
termux-wake-unlock 2>/dev/null || true

termux-notification --id sortir-status   --title "Sortir BERHENTI"   --content "Mesin sortir dimatikan." 2>/dev/null || true

echo "[STOP] Mesin sortir dimatikan."
