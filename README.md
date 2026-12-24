# 서브월드

애니 굿즈, 피규어, CD, LP를 여러 쇼핑몰에서 수집해 **작품별·종류별**로 모아 보여주고,
상품을 누르면 파는 쇼핑몰로 바로 보내주는 웹사이트.

## 구조

```
apps/
  web/   Next.js 16 (App Router) + React 19 + styled-components
  api/   Spring Boot 4 (Java 21) + JPA + Jsoup 크롤러
```

- `web`은 서버 컴포넌트에서 `api`의 REST API를 호출해 화면을 그린다.
- `api`는 쇼핑몰을 크롤링해 DB에 넣고, 읽기 전용 카탈로그 API를 제공한다.

## 실행

필요한 것: Node 24+, pnpm 11, JDK 21.

```bash
pnpm install

# 1) API (기본: 설정 없이 뜨는 파일 기반 H2, http://localhost:8080)
#    처음 한 번은 크롤링이 필요하다. 아래는 작품 10개 × 1쪽만 가볍게 수집하는 예.
#    제한 변수를 빼면 전체를 수집한다 (요청 간격 때문에 20분 안팎).
CRAWLER_RUN_ON_STARTUP=true CRAWLER_MAX_WORKS=10 CRAWLER_MAX_PAGES=1 pnpm dev:api

# 2) 웹 (http://localhost:3000)
pnpm dev:web
```

| 환경변수 | 기본값 | 설명 |
| --- | --- | --- |
| `CRAWLER_RUN_ON_STARTUP` | `false` | DB가 비어 있으면 기동 직후 크롤링 |
| `CRAWLER_MAX_WORKS` | `0` (전부) | 애니메이트에서 수집할 작품 수 상한 |
| `CRAWLER_MAX_PAGES` | `50` | 작품·카테고리당 목록 쪽수 상한 |
| `CRAWLER_ADMIN_TOKEN` | 없음 (관리자 API 꺼짐) | 관리자 API의 `X-Admin-Token` 값 |
| `NAVER_CLIENT_ID`, `NAVER_CLIENT_SECRET` | 없음 (네이버 소스 꺼짐) | 네이버 검색 API 키 |
| `CRAWLER_API_MAX_WORKS` | `100` | 네이버 검색어로 쓸 작품 수 (상품 많은 순) |
| `API_BASE_URL` (web) | `http://localhost:8080` | 웹이 호출할 API 주소 |

PostgreSQL로 돌리려면 `docker compose up -d` 후 `SPRING_PROFILES_ACTIVE=postgres pnpm dev:api`.

### 크롤링 수동 실행

매일 04:00에 자동으로 돈다 (`crawler.cron`). 수동으로는:

```bash
curl -X POST -H "X-Admin-Token: $CRAWLER_ADMIN_TOKEN" "localhost:8080/api/admin/crawl"            # 전체
curl -X POST -H "X-Admin-Token: $CRAWLER_ADMIN_TOKEN" "localhost:8080/api/admin/crawl?source=doperecord"
curl -H "X-Admin-Token: $CRAWLER_ADMIN_TOKEN" "localhost:8080/api/admin/crawl/runs"               # 이력
```

## 수집 대상

| source | 쇼핑몰 | 종류 | 작품 연결 방식 |
| --- | --- | --- | --- |
| `animate-kr` | 애니메이트 코리아 | 굿즈, CD, 블루레이, 도서 | 브랜드(=작품) 목록. 음악·블루레이·도서 분류는 상품명으로 연결 |
| `figurepresso` | 피규어프레소 | 피규어 | 상품명의 `[상태][제조사][작품명]` |
| `doperecord` | 도프레코드 | LP, CD | 상품명에 아는 작품명이 들어 있으면 연결 |
| `lpland` | LP랜드 | LP, CD | 상품명에 아는 작품명이 들어 있으면 연결 |
| `naver-shopping` | 네이버쇼핑 검색 API | 의류(브랜드 콜라보), CD, LP | 상품명에 아는 작품명이 들어 있어야 저장 |

`naver-shopping`은 **공식 API**라 키가 있어야 켜진다 (아래 "네이버 쇼핑 API"). 직접 크롤링을 허용하지 않는
판매처를 이 경로로 가져온다:

- **SPAO 등 의류 콜라보**: SPAO 자사몰 robots.txt는 Googlebot 외 전면 차단이다. `"{brand} 콜라보"`, `"{brand} {작품명}"`으로
  검색해 브랜드가 일치하는 상품만 받는다. 브랜드는 `crawler.naver.searches[].brands`에 추가한다.
- **YES24·알라딘 음반**: YES24는 공개 상품 API가 없고, 알라딘 Open API는 2026-10-30에 서비스가 종료됐다
  (호출하면 `errorCode 999`). 그래서 `"{작품명} OST"`, `"{작품명} LP"` 검색 결과 중 판매처가 두 서점인 것만 받는다.

일반 음반몰은 애니와 무관한 음반이 대부분이라, 넓은 카테고리에는 `require-work: true`를 걸어
**아는 작품과 맞는 상품만** 저장한다. 그래서 작품을 직접 알려주는 쇼핑몰(애니메이트, 피규어프레소)을 먼저 돈다.

작품명은 글자·숫자만 남긴 키로 맞춘다 ("하이큐 !!" = "하이큐!!"). "주술회전 사멸회유"처럼 부제가
붙은 표기는 이미 있는 작품으로 모은다.

### 네이버 쇼핑 API

> **주의 (2026-12 확인):** 네이버 개발자센터의 애플리케이션 등록 화면에서 "검색" API를 더 이상 고를 수 없다.
> 보도에 따르면 검색 API는 NAVER API HUB로 이관됐고 쇼핑 검색은 2026-07-31에 종료됐다고 한다 (공식 공지 원문은 미확인).
> 엔드포인트 자체는 아직 응답하지만, **새 키를 발급받을 수 없으면 이 소스는 켤 수 없다.** 이전에 발급받은 키가 있을 때만 쓸 수 있다.

1. [네이버 개발자센터](https://developers.naver.com/apps/#/register)에서 애플리케이션을 등록하고 사용 API로 "검색"을 고른다.
2. 발급된 Client ID / Secret을 `NAVER_CLIENT_ID`, `NAVER_CLIENT_SECRET` 환경변수로 넘긴다.
3. 전체 크롤링에 포함되고, 따로 돌리려면 `POST /api/admin/crawl?source=naver-shopping`.

하루 호출 한도는 25,000회. 기본 설정의 호출 수는 약 (브랜드 5 × 작품 100) + (작품 100 × 2) ≈ 700회다.
"원피스"처럼 옷 이름과 겹치는 작품은 의류 검색에서 뺐다 (`exclude-works`).

### 크롤링 원칙

- 모든 요청은 `PoliteFetcher`를 거친다: robots.txt 준수, 호스트별 요청 간격(기본 1.5초, `Crawl-delay`가 더 길면 그 값).
- 목록 페이지만 읽고 상품명·가격·썸네일 주소·상품 링크만 저장한다. 이미지는 저장하지 않고 원본 주소를 건다.
- User-Agent는 봇임을 밝힌다 (`crawler.user-agent`).
- robots.txt가 막는 곳(알라딘, YES24, HMV 검색 목록, CDJapan 목록 API 등)은 대상에서 뺐다.
- 주의: 애니메이트 코리아 등 일부 쇼핑몰의 robots.txt는 일반 봇(`*`)은 허용하지만 `ClaudeBot`·`GPTBot` 같은
  AI 수집 봇은 막는다. 이 크롤러는 가격 비교용 봇이라 `*` 규칙을 따르지만, 수집한 데이터를 AI 학습에 쓰면 안 되고,
  서비스를 공개하기 전에 각 쇼핑몰 이용약관을 확인하거나 제휴(어필리에이트) 계약으로 바꾸는 편이 안전하다.

### 쇼핑몰 추가

- **Cafe24 쇼핑몰**: 코드 없이 `apps/api/src/main/resources/application.yml`의 `crawler.cafe24`에 항목만 추가.
- **그 밖**: `SiteCrawler`를 구현하고 `CrawlerRegistry`에 등록. 파서는 네트워크와 분리해 고정 HTML로 테스트한다
  (`AnimateKoreaParserTest` 참고).

## API

| 경로 | 설명 |
| --- | --- |
| `GET /api/works?q=&page=&size=` | 작품 목록 (상품 많은 순) |
| `GET /api/works/{id}` | 작품 + 종류별 상품 수 |
| `GET /api/types` | 종류별 상품 수 |
| `GET /api/products?workId=&type=&source=&q=&sort=&page=&size=` | 상품 목록. `sort`: `latest`, `price_asc`, `price_desc` |

## 검사

```bash
pnpm test:api    # 파서·분류·API 테스트
pnpm lint:web && pnpm build:web
```
