#!/bin/sh
# install.sh — portable POSIX sh (dulu memakai path bash Termux sehingga gagal).
set -e
REPO_DIR="$(cd "$(dirname "$0")" && pwd)"
mkdir -p "$REPO_DIR/data"

echo "[1/4] Memeriksa Python..."
if ! command -v python3 >/dev/null 2>&1 && ! command -v python >/dev/null 2>&1; then
  echo "  Python belum ada. Termux: pkg install python"
  exit 1
fi
echo "  OK"

echo "[2/4] Dependensi opsional..."
if command -v pkg >/dev/null 2>&1; then
  echo "  Termux terdeteksi — memasang termux-api (butuh konfirmasi)"
  pkg install -y termux-api >/dev/null 2>&1 || echo "  lewati (boleh dipasang manual)"
else
  echo "  bukan Termux — lewati"
fi

echo "[3/4] Izin eksekusi skrip..."
chmod +x "$REPO_DIR/android/"*.sh "$REPO_DIR/android/"*.py "$REPO_DIR/cli.py" "$REPO_DIR/bot/"*.py 2>/dev/null || true

echo "[4/4] Mendaftarkan perintah 'sortir' (bukan 'start'/'stop' yang rawan bentrok)..."
if [ -n "$PREFIX" ] && [ -d "$PREFIX/bin" ]; then
  BIN="$PREFIX/bin"
elif [ -w /usr/local/bin ]; then
  BIN="/usr/local/bin"
else
  BIN=""
fi
if [ -n "$BIN" ]; then
  cat > "$BIN/sortir" << 'WRAP'
#!/bin/sh
R="$(dirname "$(readlink -f "$0")")"
for c in "$R/sortir-repo" "$HOME/sortir" "/var/minis/workspace/sortir-git"; do
  [ -f "$c/android/start.sh" ] && REPO="$c" && break
done
[ -z "$REPO" ] && REPO="$(pwd)"
case "$1" in
  start) sh "$REPO/android/start.sh" ;;
  stop)  sh "$REPO/android/stop.sh" ;;
  status) python3 "$REPO/cli.py" --status ;;
  check) python3 "$REPO/android/preflight.py" ;;
  *) echo "pakai: sortir {start|stop|status|check}"; exit 1 ;;
esac
WRAP
  chmod +x "$BIN/sortir"
  echo "  terpasang: $BIN/sortir"
  echo "  contoh: sortir start  |  sortir status  |  sortir stop"
else
  echo "  tidak ada direktori bin yang bisa ditulis; jalankan manual:"
  echo "  sh android/start.sh   /   sh android/stop.sh"
fi

echo ""
echo "[OK] Instalasi selesai."
echo "Langkah berikutnya:"
echo "  1. sortir check        (pastikan izin siap)"
echo "  2. sortir start        (mulai bekerja)"
echo "  3. sortir status       (lihat daemon)"
echo "  4. sortir stop         (berhenti)"
echo "__MINIS_DONE_27a6579c_EXIT_$?__"
cd /var/minis/workspace/sortir-git && ls -la install.sh android/install.sh.new 2>/dev/null; wc -l install.sh 2>/dev/null
echo "__MINIS_DONE_a01f2374_EXIT_$?__"
cd /var/minis/workspace/sortir-git && sh install.sh 2>&1 | grep -v "proot info" | tail -12
echo "__MINIS_DONE_2bcc0bc5_EXIT_$?__"
pkill -f watchdog.py; pkill -f watcher.py; pkill -f sambung.py; rm -f /var/minis/workspace/sortir-git/data/RUNNING; echo berhenti
echo "__MINIS_DONE_56b56811_EXIT_$?__"
echo ok
echo "__MINIS_DONE_1c9f1ed7_EXIT_$?__"
echo hidup
echo "__MINIS_DONE_77e9ac8e_EXIT_$?__"
echo ok
echo "__MINIS_DONE_6e07fdc2_EXIT_$?__"
hostname 2>/dev/null; echo ok
echo "__MINIS_DONE_2683fd15_EXIT_$?__"
echo ok
echo "__MINIS_DONE_f7c23531_EXIT_$?__"
echo ok
echo "__MINIS_DONE_c98ee687_EXIT_$?__"
true
echo "__MINIS_DONE_b582e492_EXIT_$?__"
