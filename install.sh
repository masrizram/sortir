#!/bin/sh
# Sortir installer — POSIX, aman, hanya menyentuh repo ini.
set -eu
REPO_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
DATA_DIR="$REPO_DIR/data"
mkdir -p "$DATA_DIR"

PY=python3
command -v "$PY" >/dev/null 2>&1 || PY=python
command -v "$PY" >/dev/null 2>&1 || { echo "Python belum ada. Termux: pkg install python" >&2; exit 1; }

chmod +x "$REPO_DIR/android/"*.sh "$REPO_DIR/android/"*.py "$REPO_DIR/cli.py" "$REPO_DIR/bot/"*.py 2>/dev/null || true

BIN=
if [ -n "${PREFIX:-}" ] && [ -d "$PREFIX/bin" ] && [ -w "$PREFIX/bin" ]; then
  BIN="$PREFIX/bin"
elif [ -d /usr/local/bin ] && [ -w /usr/local/bin ]; then
  BIN=/usr/local/bin
fi
if [ -n "$BIN" ]; then
  cat > "$BIN/sortir" <<WRAP
#!/bin/sh
REPO_DIR=$(printf '%s' "$REPO_DIR")
PY=python3
command -v "\$PY" >/dev/null 2>&1 || PY=python
case "\${1:-}" in
  start) exec sh "\$REPO_DIR/android/start.sh" ;;
  stop) exec sh "\$REPO_DIR/android/stop.sh" ;;
  status) exec "\$PY" "\$REPO_DIR/cli.py" --status ;;
  check) exec "\$PY" "\$REPO_DIR/android/preflight.py" ;;
  *) echo 'pakai: sortir {check|start|status|stop}' >&2; exit 2 ;;
esac
WRAP
  chmod 755 "$BIN/sortir"
  echo "[OK] perintah terpasang: $BIN/sortir"
else
  echo "[INFO] PATH bin tidak bisa ditulis; gunakan sh android/start.sh dari repo ini."
fi

# Verifikasi instalasi tanpa memulai daemon dan tanpa mengubah repo lain.
"$PY" -m py_compile "$REPO_DIR/cli.py" "$REPO_DIR/android/"*.py "$REPO_DIR/core/"*.py "$REPO_DIR/bot/"*.py
echo '[OK] Instalasi selesai. Jalankan: sortir check lalu sortir start'
