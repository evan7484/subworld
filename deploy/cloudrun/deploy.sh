#!/usr/bin/env bash
# API를 Cloud Run에 올린다. 코드가 바뀔 때마다 다시 돌린다.
set -euo pipefail
cd "$(dirname "$0")"
grep -q '^INTERNAL_API_TOKEN=' .env || printf '\nINTERNAL_API_TOKEN=%s\n' "$(openssl rand -hex 32)" >> .env
set -a; . ./.env; set +a
: "${PROJECT_ID:?}" "${REGION:?}" "${INTERNAL_API_TOKEN:?}"
g() { gcloud --project "$PROJECT_ID" --quiet "$@"; }

umask 077
env_file="$(mktemp)"
trap 'rm -f "$env_file"' EXIT
python3 env.py > "$env_file"

g services enable run.googleapis.com cloudbuild.googleapis.com artifactregistry.googleapis.com
# github.sh가 만든 권한 없는 계정이 있으면 그것으로 돌린다.
run="subworld-run@$PROJECT_ID.iam.gserviceaccount.com"
account=()
g iam service-accounts describe "$run" > /dev/null 2>&1 && account=(--service-account "$run")
# 무료 한도 안에 머물도록: 요청이 없으면 0대, 많아도 1대, 요청을 처리할 때만 CPU 요금
g run deploy subworld-api --region "$REGION" --source ../../apps/api --env-vars-file "$env_file" \
  --cpu 1 --memory 512Mi --concurrency 40 --min-instances 0 --max-instances 1 \
  --cpu-boost --cpu-throttling --allow-unauthenticated ${account[@]+"${account[@]}"}
# 이미지 저장소는 0.5GB까지 무료다. 최신 하나만 남긴다.
g artifacts repositories set-cleanup-policies cloud-run-source-deploy --location "$REGION" \
  --policy cleanup.json --no-dry-run > /dev/null

url="$(g run services describe subworld-api --region "$REGION" --format 'value(status.url)')"
# 처음 켜지는 동안에는 503을 준다.
curl -fsS -m 60 --retry 10 --retry-delay 3 --retry-all-errors "$url/actuator/health" 2> /dev/null && echo && echo "API 주소: $url"
