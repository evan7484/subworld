#!/usr/bin/env bash
# 새 코드를 받아 다시 빌드하고 띄운다.
set -euo pipefail
cd "$(dirname "$0")"
git pull --ff-only
docker compose build
docker compose up -d
docker image prune -f > /dev/null
docker compose ps
