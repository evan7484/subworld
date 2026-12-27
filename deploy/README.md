# 배포

서버 한 대에 Docker로 웹, API, PostgreSQL, Caddy(https)를 띄운다. 밖에는 80·443만 열리고 API와 DB는 컨테이너끼리만 통신한다.

## 1. 서버

오라클 Always Free 기준: Compute → Instances → Create instance.

- 이미지 Ubuntu 24.04, Shape `VM.Standard.A1.Flex` 2 OCPU·12GB (홈 리전이 춘천이면 만들 수 없다)
- 공인 IP를 켜고 SSH 개인 키를 내려받는다
- VCN의 Security List → Ingress에 TCP 80, 443을 `0.0.0.0/0`으로 추가한다

AWS Lightsail(Ubuntu)이면 Networking 탭에서 80, 443을 연다. 2GB 서버는 이미지를 빌드할 메모리가 모자랄 수 있으니 스왑을 먼저 만든다.

도메인의 A 레코드를 서버 IP로 연결한다. https 인증서는 도메인이 연결된 뒤에 Caddy가 알아서 받는다.

## 2. 설치

```bash
ssh -i <내려받은 키> ubuntu@<서버 IP>

sudo apt update && sudo apt install -y git docker.io docker-compose-v2 docker-buildx
sudo usermod -aG docker ubuntu && exit      # 다시 접속해야 적용된다

git clone https://github.com/evan7484/subworld.git && cd subworld/deploy
./init-env.sh        # .env를 만들고 비밀번호와 토큰을 새로 채운다
nano .env            # DOMAIN과 카카오·구글·YES24 값을 적는다
docker compose up -d --build
docker compose ps    # 넷 다 running, api는 healthy
```

`https://도메인`이 안 열리면 `docker compose logs caddy`를 본다. 인증서를 못 받는다면 대개 A 레코드나 80·443 포트 문제다.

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

## 4. 로그인

- 카카오 개발자 콘솔 → 카카오 로그인 → Redirect URI에 `https://도메인/auth/callback/kakao`, 플랫폼 Web에 `https://도메인`
- 구글 클라우드 콘솔 → OAuth 클라이언트 → 승인된 리디렉션 URI에 `https://도메인/auth/callback/google`, 동의 화면을 "프로덕션"으로 게시

카카오 회원번호는 카카오 앱이 같으면 그대로라 `ADMIN_KAKAO_IDS`도 로컬 값을 쓰면 된다.

로그인하지 않은 사람의 기록은 브라우저에 주소별로 저장된다. `localhost`에서 적은 기록은 로그인해서 백업한 뒤 덤프를 만들어야 옮겨진다.

## 5. 운영

```bash
./update.sh          # 새 코드 받아 다시 띄우기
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

## 6. 정식 공개 전

- `Caddyfile`의 `X-Robots-Tag` 줄은 검색 엔진 노출을 막는다. 공개할 때 지운다.
- 굿스마일 공식 사진과 상품 정보를 쓰는 문제를 정리한다.
