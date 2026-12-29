#!/usr/bin/env bash
# main에 병합하면 GitHub Actions가 API를 배포하도록 권한을 만든다. deploy.sh로 한 번 올린 뒤 처음 한 번만 돌린다.
# 비밀 키를 만들지 않는다. 이 저장소의 main에서 도는 ci.yml만 잠깐 쓰는 권한을 받는다.
set -euo pipefail
cd "$(dirname "$0")"
set -a; . ./.env; set +a
: "${PROJECT_ID:?}" "${REGION:?}"
repo=evan7484/subworld
g() { gcloud --project "$PROJECT_ID" --quiet "$@"; }
number="$(g projects describe "$PROJECT_ID" --format 'value(projectNumber)')"
repo_id="$(gh api "repos/$repo" --jq .id)"
run="subworld-run@$PROJECT_ID.iam.gserviceaccount.com"
deploy="github-deploy@$PROJECT_ID.iam.gserviceaccount.com"

g services enable iamcredentials.googleapis.com sts.googleapis.com
for name in subworld-run github-deploy; do
  g iam service-accounts describe "$name@$PROJECT_ID.iam.gserviceaccount.com" > /dev/null 2>&1 \
    || g iam service-accounts create "$name"
done

# API는 구글 서비스를 쓰지 않으므로 아무 권한도 없는 계정으로 돌린다.
g run services update subworld-api --region "$REGION" --service-account "$run"

# 배포 계정: 이미지 올리기, 이 서비스 고치기, 위 계정으로 돌리기만 할 수 있다.
g artifacts repositories add-iam-policy-binding cloud-run-source-deploy --location "$REGION" \
  --member "serviceAccount:$deploy" --role roles/artifactregistry.writer > /dev/null
g run services add-iam-policy-binding subworld-api --region "$REGION" \
  --member "serviceAccount:$deploy" --role roles/run.developer > /dev/null
g iam service-accounts add-iam-policy-binding "$run" \
  --member "serviceAccount:$deploy" --role roles/iam.serviceAccountUser > /dev/null

g iam workload-identity-pools describe github --location global > /dev/null 2>&1 \
  || g iam workload-identity-pools create github --location global
condition="assertion.repository_id == '$repo_id' && assertion.ref == 'refs/heads/main' && assertion.event_name in ['push', 'workflow_dispatch'] && assertion.workflow_ref == '$repo/.github/workflows/ci.yml@refs/heads/main'"
provider=(--location global --workload-identity-pool github --issuer-uri https://token.actions.githubusercontent.com
  --attribute-mapping "google.subject=assertion.sub,attribute.repository_id=assertion.repository_id"
  --attribute-condition "$condition")
if g iam workload-identity-pools providers describe subworld --location global --workload-identity-pool github > /dev/null 2>&1; then
  g iam workload-identity-pools providers update-oidc subworld "${provider[@]}"
else
  g iam workload-identity-pools providers create-oidc subworld "${provider[@]}"
fi
g iam service-accounts add-iam-policy-binding "$deploy" --role roles/iam.workloadIdentityUser \
  --member "principalSet://iam.googleapis.com/projects/$number/locations/global/workloadIdentityPools/github/attribute.repository_id/$repo_id" > /dev/null
echo "ci.yml의 workload_identity_provider: projects/$number/locations/global/workloadIdentityPools/github/providers/subworld"
