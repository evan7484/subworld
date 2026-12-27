#!/usr/bin/env bash
# 개발용 H2 DB(apps/api/data)를 PostgreSQL 덤프로 바꾼다. 로컬에서 한 번 돌리고 결과 파일을 서버에서 restore.sh로 넣는다.
# 임시 PostgreSQL에 API가 표를 만들게 한 뒤 내용을 옮긴다. 원본은 읽기만 한다. API가 켜져 있어도 된다.
set -euo pipefail
cd "$(dirname "$0")"
h2="$(find ~/.gradle/caches -name 'h2-2.4*.jar' ! -name '*sources*' | head -1)"
[ -n "$h2" ] || { echo "H2 라이브러리를 못 찾았습니다. pnpm test:api를 한 번 돌리세요."; exit 1; }
umask 077
work="$(mktemp -d)"
id="subworld-export-$$"
cleanup() { docker rm -f "$id-api" "$id-db" > /dev/null 2>&1 || true; docker network rm "$id" > /dev/null 2>&1 || true; rm -rf "$work"; }
trap cleanup EXIT

h2_sql() { java -cp "$h2" org.h2.tools.Shell -url "jdbc:h2:file:$(realpath ../apps/api/data)/subculture;MODE=PostgreSQL;AUTO_SERVER=TRUE;IFEXISTS=TRUE" -user sa -password "" -sql "$1"; }
pg() { docker exec -i "$id-db" psql -q -At -v ON_ERROR_STOP=1 -U subculture -d subculture "$@"; }

echo "1/4 H2에서 꺼내는 중"
# 한 트랜잭션처럼 한 시점의 내용을 쓰려고 백업본에서 꺼낸다.
h2_sql "backup to '$work/copy.zip'" > /dev/null
(cd "$work" && unzip -q copy.zip)
h2_copy() { java -cp "$h2" org.h2.tools.Shell -url "jdbc:h2:file:$work/subculture;MODE=PostgreSQL;IFEXISTS=TRUE" -user sa -password "" -sql "$1"; }
h2_copy "call csvwrite('$work/columns.csv', 'select lower(table_name), lower(column_name) from information_schema.columns where table_schema=''PUBLIC'' order by 1, ordinal_position', 'writeColumnHeader=false fieldDelimiter=')" > /dev/null
echo "2/4 PostgreSQL에 표 만드는 중"
docker build -q -t subworld-api-export ../apps/api > /dev/null
docker network create "$id" > /dev/null
docker run -d --name "$id-db" --network "$id" -e POSTGRES_DB=subculture -e POSTGRES_USER=subculture -e POSTGRES_PASSWORD=export postgres:17 > /dev/null
until docker exec "$id-db" pg_isready -h 127.0.0.1 -U subculture > /dev/null 2>&1; do sleep 1; done
docker run -d --name "$id-api" --network "$id" -e SPRING_PROFILES_ACTIVE=postgres -e "DB_URL=jdbc:postgresql://$id-db:5432/subculture" -e DB_PASSWORD=export subworld-api-export > /dev/null
for _ in $(seq 90); do docker exec "$id-api" curl -fsS localhost:8080/actuator/health > /dev/null 2>&1 && ready=1 && break; sleep 1; done
[ -n "${ready:-}" ] || { docker logs --tail 40 "$id-api"; exit 1; }
docker stop "$id-api" > /dev/null

echo "3/4 옮기는 중"
# 코드에서 없앤 컬럼이 H2 파일에는 남아 있을 수 있다. 지금 쓰는 것만 옮긴다.
pg -c "select table_name || ',' || column_name from information_schema.columns where table_schema='public'" | sort > "$work/pg.csv"
sort "$work/columns.csv" | comm -23 - "$work/pg.csv" | sed 's/^/  이제 안 쓰는 컬럼이라 뺌: /'
sort "$work/columns.csv" | comm -12 - "$work/pg.csv" > "$work/common.csv"
tables="$(cut -d, -f1 "$work/common.csv" | sort -u)"
sql=""
for t in $tables; do
  cols="$(awk -F, -v t="$t" '$1==t{printf "%s%s", s, $2; s=", "}' "$work/common.csv")"
  echo "$cols" > "$work/$t.cols"
  sql+="call csvwrite('$work/$t.csv', 'select $cols from $t', 'charset=UTF-8 nullString=\\\\N');"
done
h2_copy "$sql" > /dev/null
{
  echo "begin; set session_replication_role = replica;"
  # 종류 목록을 못박은 CHECK가 있으면 나중에 새 종류를 추가할 수 없다.
  pg -c "select format('alter table %s drop constraint %I;', conrelid::regclass, conname) from pg_constraint where contype='c' and connamespace='public'::regnamespace"
  echo "truncate $(echo $tables | tr ' ' ',');"
  for t in $tables; do
    echo "copy $t ($(cat "$work/$t.cols")) from stdin with (format csv, header, null '\\N');"
    cat "$work/$t.csv"
    echo '\.'
  done
  pg -c "select format('select setval(pg_get_serial_sequence(%L, %L), coalesce(max(%I), 0) + 1, false) from %I;', table_name, column_name, column_name, table_name) from information_schema.columns where table_schema='public' and is_identity='YES'"
  echo "commit;"
} > "$work/load.sql"
pg < "$work/load.sql" > /dev/null

echo "4/4 건수 대조"
bad=0
for t in $tables; do
  h2_count="$(h2_copy "select count(*) from $t" | grep -Eo '^[0-9]+' | head -1)"
  pg_count="$(pg -c "select count(*) from $t")"
  printf '  %-18s H2 %7s  PostgreSQL %7s\n' "$t" "$h2_count" "$pg_count"
  [ "$h2_count" = "$pg_count" ] || bad=1
done
[ "$bad" = 0 ] || { echo "건수가 다릅니다."; exit 1; }
mkdir -p out
file="out/subworld-$(date +%Y%m%d-%H%M%S).dump"
docker exec "$id-db" pg_dump -U subculture -Fc --no-owner subculture > "$file"
echo "완료: deploy/$file (사용자 계정이 들어 있으니 공유하거나 커밋하지 마세요)"
