#!/usr/bin/env bash
# DB를 backups/에 저장하고 14일이 지난 것은 지운다. cron으로 매일 돌린다.
set -euo pipefail
cd "$(dirname "$0")"
umask 077
mkdir -p backups
file="backups/subworld-$(date +%Y%m%d-%H%M%S).dump"
docker compose exec -T db pg_dump -U subculture -Fc subculture > "$file.part"
mv "$file.part" "$file"
find backups -name 'subworld-*.dump' -mtime +14 -delete
echo "$file"
