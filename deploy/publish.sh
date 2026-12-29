#!/usr/bin/env bash
# 이 컴퓨터의 상품 데이터를 공개 서버에 반영한다. 로컬 API가 켜져 있어야 한다.
# ./publish.sh          지금 있는 내용을 바로 반영
# ./publish.sh crawl    새로 수집하고 반영 (한 시간쯤 걸린다. 끝까지 켜 둔다)
set -euo pipefail
cd "$(dirname "$0")"
api=http://localhost:8080/api/admin
umask 077
header="$(mktemp)"
trap 'rm -f "$header"' EXIT
sed -n 's/^CRAWLER_ADMIN_TOKEN=/X-Admin-Token: /p' ../apps/api/.env > "$header"
if [ "${1:-}" = crawl ]; then
  curl -fsS -X POST -H "@$header" "$api/crawl" > /dev/null
  echo "수집을 시작했습니다. 끝나면 자동으로 반영합니다."
  exit
fi
curl -fsS -X POST -H "@$header" "$api/publish" > /dev/null
while r="$(curl -fsS -H "@$header" "$api/publish")"; [[ "$r" == *'"running":true'* ]]; do sleep 2; done
echo "$r"
[[ "$r" == *'"error":null'* ]]
