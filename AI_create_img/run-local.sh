#!/usr/bin/env bash
# Chay DM-VTON tren GPU local: ./run-local.sh [--port 8081] [--lan] [--model-only]
set -euo pipefail
cd "$(dirname "$0")"
if [ -x .venv/bin/python ]; then VENV=.venv; elif [ -d .venv/Scripts ]; then VENV=.venv-unix; else VENV=.venv; fi
PY="$VENV/bin/python"
[ -x "$PY" ] || python3 -m venv "$VENV"
if [ ! -f "$VENV/.req-installed" ] || [ requirements.txt -nt "$VENV/.req-installed" ]; then
  "$PY" -m pip install -q -r requirements.txt
  touch "$VENV/.req-installed"
fi
exec "$PY" start_local.py "$@"
