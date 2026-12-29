"""저장소 맨 위 .env.local의 Neon 주소(`neon env pull`이 적는다)를 나눠 Cloud Run용 환경변수(JSON)를 출력하고, 로컬 API의 .env에 반영할 곳(PUBLISH_DB_*)을 적는다."""
import json
import os
import pathlib
import sys
from urllib.parse import unquote, urlsplit

root = pathlib.Path(__file__).resolve().parents[2]
found = [line.partition("=")[2].strip().strip("\"'") for line in (root / ".env.local").read_text().splitlines()
         if line.startswith("DATABASE_URL_UNPOOLED=")]
if not found:
    sys.exit(".env.local에 DATABASE_URL_UNPOOLED가 없습니다. neon env pull을 먼저 돌리세요.")
url = urlsplit(found[-1])
if url.scheme not in ("postgresql", "postgres") or not (url.hostname and url.username and url.password):
    sys.exit("DATABASE_URL_UNPOOLED가 postgresql://사용자:비밀번호@호스트/DB 모양이 아닙니다.")
db = {
    "URL": f"jdbc:postgresql://{url.hostname}{url.path}?sslmode=require",
    "USERNAME": unquote(url.username),
    "PASSWORD": unquote(url.password),
}

local = root / "apps/api/.env"
lines = local.read_text().splitlines() if local.exists() else []
lines = [line for line in lines if not line.startswith("PUBLISH_DB_")]
local.write_text("\n".join(lines + [f"PUBLISH_DB_{k}={v}" for k, v in db.items()]) + "\n")
local.chmod(0o600)

print(json.dumps({
    "SPRING_PROFILES_ACTIVE": "postgres,cloud",
    "INTERNAL_API_TOKEN": os.environ["INTERNAL_API_TOKEN"],
    **{f"DB_{k}": v for k, v in db.items()},
    **({"SENTRY_DSN": os.environ["SENTRY_DSN"]} if os.environ.get("SENTRY_DSN") else {}),
}))
