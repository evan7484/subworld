#!/usr/bin/env bash
# 덤프로 DB를 통째로 바꾼다. 지금 있는 데이터는 먼저 백업한다.
# 사용법: ./restore.sh subworld.dump
set -euo pipefail
dump="$(realpath "${1:?덤프 파일을 적으세요}")"
cd "$(dirname "$0")"
docker compose up -d --wait db
docker compose exec -T db pg_restore -l < "$dump" > /dev/null  # 깨진 파일이면 여기서 멈춘다
./backup.sh
docker compose stop api web
docker compose exec -T db psql -q -v ON_ERROR_STOP=1 -U subculture -d postgres \
  -c 'drop database subculture with (force)' -c 'create database subculture'
docker compose exec -T db pg_restore -U subculture -d subculture --no-owner --exit-on-error < "$dump"
docker compose up -d
echo "복원했습니다."
