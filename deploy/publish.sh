#!/usr/bin/env bash
# 관리자 페이지에서 고친 것처럼 지금 있는 내용만 공개 서버에 반영한다. 로컬 API가 켜져 있어야 한다.
# 새로 수집해 반영하려면 저장소 맨 위에서 pnpm collect.
set -euo pipefail
cd "$(dirname "$0")"
api=http://localhost:8080/api/admin
umask 077
header="$(mktemp)"
trap 'rm -f "$header"' EXIT
sed -n 's/^CRAWLER_ADMIN_TOKEN=/X-Admin-Token: /p' ../apps/api/.env > "$header"
curl -fsS -X POST -H "@$header" "$api/publish" > /dev/null
while r="$(curl -fsS -H "@$header" "$api/publish")"; [[ "$r" == *'"running":true'* ]]; do sleep 2; done
echo "$r"
[[ "$r" == *'"error":null'* ]]
