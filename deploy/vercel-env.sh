#!/usr/bin/env bash
# Vercel 프로덕션 환경변수를 채운다. 값은 화면에 나오지 않는다.
# AUTH_SECRET은 새로 만든다. 다시 돌리면 로그인이 모두 풀린다.
# 사용법: ./vercel-env.sh <API 주소> <사이트 주소> [INTERNAL_API_TOKEN이 든 .env]
set -euo pipefail
api="${1:?API 주소를 적으세요}" site="${2:?사이트 주소를 적으세요}"
cd "$(dirname "$0")"
token_env="${3:-cloudrun/.env}" login_env=../apps/web/.env
link="$(mktemp -d)"
trap 'rm -rf "$link"' EXIT

value() { sed -n "s/^$1=//p" "$2" | tail -1 | sed -E "s/^\"(.*)\"$/\1/; s/^'(.*)'$/\1/"; }
put() {
  [ -n "$2" ] || { echo "건너뜀 (값 없음): $1"; return; }
  printf '%s' "$2" | vercel env add "$1" production --force --sensitive --yes --cwd "$link" > /dev/null 2>&1 || { echo "실패: $1"; exit 1; }
  echo "넣음: $1"
}

vercel link --project subworld --yes --cwd "$link" > /dev/null 2>&1
put API_BASE_URL "$api"
put AUTH_URL "$site"
put INTERNAL_API_TOKEN "$(value INTERNAL_API_TOKEN "$token_env")"
put AUTH_SECRET "$(openssl rand -hex 32)"
# ADMIN_API_TOKEN은 넣지 않는다. 상품을 고치는 일은 로컬 관리자 페이지에서 하고, 공개 사이트의 관리자는 제보만 처리한다.
for k in ADMIN_KAKAO_IDS KAKAO_CLIENT_ID KAKAO_CLIENT_SECRET GOOGLE_CLIENT_ID GOOGLE_CLIENT_SECRET YES24_API_KEY; do
  put "$k" "$(value "$k" "$login_env")"
done
echo "다시 배포해야 적용됩니다: vercel redeploy ${site#https://}"
