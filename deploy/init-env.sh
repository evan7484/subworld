#!/usr/bin/env bash
# .env를 만들고 이 서버에서만 쓸 비밀값을 채운다. 이미 있으면 건드리지 않는다.
set -euo pipefail
cd "$(dirname "$0")"
[ -e .env ] && { echo ".env가 이미 있습니다."; exit 1; }
umask 077
while IFS= read -r line; do
  case "$line" in
    DB_PASSWORD=|AUTH_SECRET=|INTERNAL_API_TOKEN=|ADMIN_API_TOKEN=) echo "$line$(openssl rand -hex 32)" ;;
    *) echo "$line" ;;
  esac
done < .env.example > .env
echo "deploy/.env를 만들었습니다. DOMAIN과 카카오·구글·YES24 값을 적으세요."
