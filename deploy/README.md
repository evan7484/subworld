# 배포

| 역할 | 위치 |
|---|---|
| 화면 | Vercel (`https://subworld.vercel.app`). main에 병합하면 알아서 배포된다 |
| API | Google Cloud Run. 요청이 없으면 꺼진다 |
| DB | Neon PostgreSQL |
| 제보와 신고 처리 | 공개 사이트의 `/admin` (본인 카카오 계정) |
| 수집, 상품 수정 관리자 페이지 | 이 컴퓨터. 끝나면 바뀐 상품만 Neon에 보낸다 |

상품 데이터의 원본은 이 컴퓨터(`apps/api/data`), 사용자 기록의 원본은 Neon이다. 반영할 때마다 사용자 기록을 `apps/api/data/user-backup`에 받아 둔다.

## 처음 한 번

1. [Neon](https://neon.com)에서 프로젝트를 만든다. 지역은 Singapore. 저장소 맨 위에서 `neon link`와 `neon env pull`을 하면 접속 정보가 `.env.local`에 적힌다.
2. 구글 클라우드에 새 프로젝트를 만들고 결제 계정을 연결한다. 로그인용 프로젝트와 따로 둬야 결제가 끊겨도 서로 영향이 없다.
3. [gcloud](https://cloud.google.com/sdk/docs/install-sdk)를 깔고 `gcloud auth login`.
4. `cd deploy/cloudrun && cp .env.example .env`, `PROJECT_ID`를 채운다.
5. `./budget.sh` → `./deploy.sh`. 빈 DB에 표가 만들어지고 API 주소가 나온다. 반영할 곳도 `apps/api/.env`에 적힌다.
6. 로컬 API를 다시 켠 뒤 `deploy/publish.sh`. 처음에는 로컬의 사용자 기록도 같이 간다.
7. `deploy/vercel-env.sh <API 주소> https://subworld.vercel.app` → `vercel redeploy subworld.vercel.app`
8. `deploy/cloudrun/github.sh`: main에 병합하면 API가 배포되도록 권한을 만든다. 비밀 키는 만들지 않는다.
9. 로그인 주소를 등록한다.
   - 카카오 개발자 콘솔 → 앱 → 플랫폼 키 → REST API 키 → 카카오 로그인 리다이렉트 URI에 `https://subworld.vercel.app/auth/callback/kakao`
   - 구글 클라우드 콘솔 → OAuth 클라이언트 → 승인된 리디렉션 URI에 `https://subworld.vercel.app/auth/callback/google`, 동의 화면을 "프로덕션"으로 게시

새 제보를 디스코드로 받으려면 채널 설정 → 연동 → 웹후크에서 주소를 만들어 `vercel env add DISCORD_WEBHOOK_URL production --sensitive`로 넣고 다시 배포한다.

찜 알림(웹 푸시)은 Vercel에 `VAPID_PUBLIC_KEY`, `VAPID_PRIVATE_KEY`(`npx web-push generate-vapid-keys`), `CRON_SECRET`(`openssl rand -hex 32`)이 있어야 켜진다. 매일 낮 12시대에 Vercel Cron이 `/push/run`을 불러 새 소식을 보낸다. VAPID 키를 바꾸면 이미 켠 알림이 모두 끊긴다.

방문 통계(GA4)는 Vercel의 `NEXT_PUBLIC_GA_ID`, 오류 수집(Sentry)은 Vercel의 `NEXT_PUBLIC_SENTRY_DSN`과 `cloudrun/.env`의 `SENTRY_DSN`을 넣으면 켜진다. 셋 다 공개돼도 되는 값이다. `NEXT_PUBLIC_`은 빌드할 때 들어가므로 넣은 뒤 다시 배포하고, API는 `deploy.sh`를 돌린다. GA 관리 화면의 "향상된 측정 → 페이지 조회 → 브라우저 기록 이벤트"는 꺼야 화면 이동을 두 번 세지 않는다.

Neon 무료 한도(저장 용량, 켜져 있던 시간, 보낸 데이터)는 Vercel Cron이 매일 낮 12시쯤 `/usage/run`으로 확인해, 월요일마다 그리고 70%를 넘은 동안 매일 디스코드로 알린다. Vercel의 `NEON_USAGE_KEY`(이 프로젝트에만 쓸 수 있는 Neon 키)와 `DISCORD_WEBHOOK_URL`이 필요하다.

도감의 원본은 맥의 DB다. 공개 사이트에서 관리자가 고친 이름·성별·장르는 바로 보이면서 `catalog_edit` 표에도 쌓이고, 수집이 끝나 반영하기 직전에 맥이 가져와 원본에 적용한 뒤 지운다. 피규어 묶음과 작품 대표 사진은 로컬에서만 고친다.

## 평소

```bash
pnpm collect                 # 새로 수집하고 반영. 일주일에 두세 번. API는 알아서 켜고 끈다
deploy/publish.sh            # 관리자 페이지에서 고친 것만 바로 반영
deploy/cloudrun/deploy.sh    # 환경변수나 크기를 바꿀 때. API 코드는 main에 병합하면 GitHub Actions가 올린다
```

표가 바뀌는 코드라면 API 배포가 끝난 뒤에 반영한다. 화면(Vercel)이 API보다 몇 분 먼저 바뀌므로, 화면이 새 API를 쓰면 API를 먼저 병합한다. 배포만 다시 하려면 `gh workflow run ci.yml`.

## 요금

- Cloud Run은 월 180,000 vCPU초, 이미지 저장 0.5GB, 나가는 데이터 1GB까지 무료다. Neon은 1GB, 월 100 CU시간, 전송 5GB를 넘으면 요금 대신 멈춘다.
- `budget.sh`가 만든 함수는 예산을 넘기면 결제를 끊는다. 집계가 늦어 조금 넘길 수 있다. 끊기면 API가 멈추고, 콘솔의 Billing에서 다시 연결한 뒤 `deploy.sh`를 돌려야 한다.

## 검색 노출

`apps/web/src/app/robots.ts`와 `sitemap.ts`가 정한다. 작품, 넨도로이드, 여러 쇼핑몰에서 파는 피규어만 알리고 상품 상세와 필터 화면은 막는다. 다 열면 검색 로봇이 무료 한도를 쓴다.

---

# 서버 한 대로 옮길 때

오라클 같은 서버가 생기면 API와 DB를 `compose.yml`로 옮길 수 있다. 2GB 이상이어야 하고 수집도 서버가 한다.

## 1. 서버

오라클 Always Free 기준: Compute → Instances → Create instance.

- 이미지 Ubuntu 24.04, Shape `VM.Standard.A1.Flex` 2 OCPU·12GB (홈 리전이 춘천이면 만들 수 없다)
- 공인 IP를 켜고 SSH 개인 키를 내려받는다
- VCN의 Security List → Ingress에 TCP 80, 443을 `0.0.0.0/0`으로 추가한다

AWS Lightsail(Ubuntu)이면 Networking 탭에서 80, 443을 연다. 2GB 서버는 이미지를 빌드할 메모리가 모자랄 수 있으니 스왑을 먼저 만든다.

API 주소는 방문자에게 보이지 않으니 도메인이 없어도 된다. IP가 1.2.3.4면 `1-2-3-4.sslip.io`가 그 서버를 가리킨다. 도메인이 있으면 A 레코드를 서버 IP로 연결한다. https 인증서는 Caddy가 알아서 받는다.

## 2. 설치

```bash
ssh -i <내려받은 키> ubuntu@<서버 IP>

sudo apt update && sudo apt install -y git docker.io docker-compose-v2 docker-buildx
sudo usermod -aG docker ubuntu && exit      # 다시 접속해야 적용된다

git clone https://github.com/evan7484/subworld.git && cd subworld/deploy
./init-env.sh        # .env를 만들고 비밀번호와 토큰을 새로 채운다
nano .env            # DOMAIN을 적는다
docker compose up -d --build
docker compose ps    # 셋 다 running, api는 healthy
```

`https://<DOMAIN>/api/works`가 안 열리면 `docker compose logs caddy`를 본다. 인증서를 못 받는다면 대개 A 레코드나 80·443 포트 문제다.

## 3. 지금 데이터 옮기기

로컬에서 덤프를 만들고 서버로 보내 넣는다. 사용자 계정과 기록이 들어 있는 파일이니 저장소에 올리지 않는다.

```bash
# 로컬 (Docker가 켜져 있어야 한다)
deploy/export-h2.sh
scp -i <키> deploy/out/subworld-*.dump ubuntu@<서버 IP>:subworld/deploy/

# 서버
./restore.sh subworld-<날짜>.dump && rm subworld-<날짜>.dump
```

데이터 없이 시작했다면 수집을 직접 돌린다.

```bash
docker compose exec api sh -c 'curl -X POST -H "X-Admin-Token: $CRAWLER_ADMIN_TOKEN" localhost:8080/api/admin/crawl'
```

## 4. Vercel 연결

서버의 `.env`를 내려받아 `deploy/vercel-env.sh https://<DOMAIN> https://subworld.vercel.app <받은 .env>`를 돌리고 다시 배포한다. 그 뒤 받은 파일은 지운다.

## 5. 운영

```bash
./update.sh          # 새 API 코드 받아 다시 띄우기 (웹은 main에 병합하면 Vercel이 알아서 한다)
./backup.sh          # backups/에 DB 저장, 14일 지난 것은 삭제
./restore.sh backups/<파일>
docker compose logs -f api
```

매일 새벽 3시 30분 백업 (`crontab -e`, 서버 시간대는 `sudo timedatectl set-timezone Asia/Seoul`):

```
30 3 * * * /home/ubuntu/subworld/deploy/backup.sh >> /home/ubuntu/backup.log 2>&1
```

백업이 서버 안에만 있으면 서버가 없어질 때 같이 없어진다. 오라클 무료 서버는 사용량이 적으면 회수될 수 있으니 가끔 로컬로 내려받는다:
`scp -i <키> "ubuntu@<서버 IP>:subworld/deploy/backups/*" <보관할 곳>`
