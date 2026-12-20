#!/usr/bin/env bash
# Chạy toàn bộ backend TRÊN MÁY (không Docker) để code cho nhanh:
#   backend Spring :8080   tìm ảnh (embedding) :8082   thử đồ (Gemini) :8081
# Chỉ database vẫn chạy trong Docker:  docker compose up -d db
# Log từng service: be/.logs/<tên>.log     Dừng tất cả: Ctrl+C
set -euo pipefail
cd "$(dirname "$0")"
ROOT=$PWD

# Nạp be/.env thành biến môi trường
set -a; source ./.env; set +a
export DATABASE_URL="postgresql://${DB_USERNAME:-postgres}:${DB_PASSWORD}@localhost:${DB_HOST_PORT:-5433}/mobile_ck"
export INTERNAL_SERVICE_TOKEN="${TRYON_SERVICE_KEY:-}"

if ! (exec 3<>/dev/tcp/127.0.0.1/"${DB_HOST_PORT:-5433}") 2>/dev/null; then
  echo ">> Database chưa chạy. Bật bằng: docker compose up -d db"; exit 1
fi

mkdir -p .logs
PIDS=()
cleanup() { echo; echo ">> Dừng các service"; kill "${PIDS[@]}" 2>/dev/null || true; wait 2>/dev/null || true; }
trap cleanup EXIT INT TERM

start() { # start <tên> <thư mục> <lệnh...>
  local name=$1 dir=$2; shift 2
  (cd "$dir" && exec "$@") > ".logs/$name.log" 2>&1 &
  PIDS+=($!)
  echo ">> $name (pid $!) -> be/.logs/$name.log"
}

# Thử đồ: tạo venv lần đầu
TRYON=AI_create_img
if [ ! -x "$TRYON/.venv/bin/uvicorn" ]; then
  python3 -m venv "$TRYON/.venv" && "$TRYON/.venv/bin/pip" install -q -r "$TRYON/requirements.txt"
fi

start backend   backend                         ./mvnw -q spring-boot:run
start embedding AI_search_img/embedding-service env PORT="${EMBEDDING_PORT:-8082}" ./run.sh
start tryon     "$TRYON"                        .venv/bin/uvicorn app:app --host 0.0.0.0 --port "${TRYON_PORT:-8081}" --reload

echo ">> Backend:  http://localhost:8080/api   (emulator: http://10.0.2.2:8080/api/)"
echo ">> Tìm ảnh:  http://localhost:${EMBEDDING_PORT:-8082}/docs"
echo ">> Thử đồ:   http://localhost:${TRYON_PORT:-8081}/docs"
echo ">> Ctrl+C để dừng. Xem log: tail -f be/.logs/backend.log"
wait -n "${PIDS[@]}"; echo ">> Một service đã dừng, xem log trong be/.logs/"
