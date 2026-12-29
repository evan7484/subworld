#!/usr/bin/env bash
# 예산과, 예산을 넘기면 결제를 끊는 함수를 만든다. 처음 한 번만 돌린다. API를 올리기 전에 한다.
# 구글의 요금 집계가 몇 시간 늦을 수 있어, 끊기기 전에 예산을 조금 넘길 수는 있다.
set -euo pipefail
cd "$(dirname "$0")"
set -a; . ./.env; set +a
: "${PROJECT_ID:?}" "${REGION:?}" "${BUDGET_AMOUNT:?}"
g() { gcloud --project "$PROJECT_ID" --quiet "$@"; }
topic=billing-alerts
sa="billing-stop@$PROJECT_ID.iam.gserviceaccount.com"

billing="$(g billing projects describe "$PROJECT_ID" --format 'value(billingAccountName)')"
billing="${billing#billingAccounts/}"
[ -n "$billing" ] || { echo "프로젝트에 결제 계정이 연결되어 있지 않습니다."; exit 1; }

g services enable cloudbilling.googleapis.com billingbudgets.googleapis.com pubsub.googleapis.com \
  cloudfunctions.googleapis.com run.googleapis.com cloudbuild.googleapis.com eventarc.googleapis.com \
  artifactregistry.googleapis.com
g pubsub topics describe "$topic" > /dev/null 2>&1 || g pubsub topics create "$topic"
g iam service-accounts describe "$sa" > /dev/null 2>&1 || g iam service-accounts create billing-stop
# 이 프로젝트의 결제 연결만 바꿀 수 있는 권한
for role in roles/billing.projectManager roles/browser roles/run.invoker; do
  g projects add-iam-policy-binding "$PROJECT_ID" --member "serviceAccount:$sa" --role "$role" --condition None > /dev/null
done

g functions deploy billing-stop --gen2 --runtime nodejs24 --region "$REGION" --source billing-stop \
  --entry-point stopBilling --trigger-topic "$topic" --service-account "$sa" --trigger-service-account "$sa" \
  --memory 256Mi --max-instances 1 \
  --set-env-vars "STOP_PROJECT_ID=$PROJECT_ID,DISCORD_WEBHOOK_URL=${DISCORD_WEBHOOK_URL:-}"

# 1%, 50%, 100%에서 결제 관리자에게 이메일도 간다.
if [ -z "$(g billing budgets list --billing-account "$billing" --filter 'displayName=subworld' --format 'value(name)')" ]; then
  g billing budgets create --billing-account "$billing" --display-name subworld --budget-amount "$BUDGET_AMOUNT" \
    --filter-projects "projects/$PROJECT_ID" --threshold-rule percent=0.01 --threshold-rule percent=0.5 \
    --threshold-rule percent=1.0 --notifications-rule-pubsub-topic "projects/$PROJECT_ID/topics/$topic"
fi
echo "예산 $BUDGET_AMOUNT 을 넘기면 결제가 끊깁니다."
