# 서브월드

애니 굿즈, 피규어, CD, LP를 여러 쇼핑몰에서 수집해 **작품별·종류별**로 모아 보여주고,
상품을 누르면 파는 쇼핑몰로 바로 보내주는 웹사이트.

- **작품 페이지**: 쇼핑몰에서 모은 굿즈·피규어·음반에 더해 YES24의 원작 도서·음반·블루레이를 함께 보여준다.
- **발매 일정** (`/releases`): 상품명에 적힌 발매 월과 YES24 예약·신간을 월별로 모은다. 가챠는 `?kind=gacha`로 따로 본다.
- **가격 변동** (`/products/{id}`, `/deals`): 수집할 때마다 가격을 비교해 이력을 남기고, 최근 30일 안에 내린 상품을 모은다.
- **중고 찾기**: 작품·상품 화면에서 번개장터·당근·중고나라 검색 결과로 보낸다 (수집하지 않고 링크만 건다).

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
| `API_BASE_URL` (web) | `http://localhost:8080` | 웹이 호출할 API 주소 |
| `YES24_API_KEY` (web) | 없음 (YES24 진열 꺼짐) | YES24 Open API 키. `apps/web/.env`에 둔다 |
| `NENDOROID_SYNC` | `true` | 크롤링이 끝날 때마다 넨도로이드 도감도 갱신 |
| `INTERNAL_API_TOKEN` (api, web) | 없음 (계정 백업 꺼짐) | 웹 서버가 사용자 기록 API를 부를 때 쓰는 값. 양쪽이 같아야 한다 |
| `AUTH_URL`, `AUTH_SECRET` (web) | `http://localhost:3000`, 없음 | 로그인 리디렉션의 기준 주소, 세션 쿠키 서명 키(32자 이상) |
| `KAKAO_CLIENT_ID`·`KAKAO_CLIENT_SECRET`, `GOOGLE_CLIENT_ID`·`GOOGLE_CLIENT_SECRET` (web) | 없음 (로그인 꺼짐) | 소셜 로그인 키 |
| `ADMIN_API_TOKEN`, `ADMIN_KAKAO_IDS` (web) | 없음 (관리자 없음) | 관리자 화면용. 토큰은 `CRAWLER_ADMIN_TOKEN`과 같은 값, 뒤는 관리자의 카카오 회원번호 |

비밀값은 `apps/api/.env`와 `apps/web/.env`에 둔다 (둘 다 git에서 제외, 각 폴더의 `.env.example` 참고).
API는 기동할 때 `apps/api/.env`를 읽는다.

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
| `figurefarm` | 피규어팜 | 피규어 | 쇼핑몰의 작품별 분류 |
| `maniahouse` | 매니아하우스 | 피규어 | 쇼핑몰의 작품별 분류 |
| `comics-art` | 코믹스아트 | 피규어, 굿즈, 가챠 | 상품명에 아는 작품명이 들어 있으면 연결 |
| `gacha-shop` | 대철이네 가챠 | 가챠 | 상품명에 아는 작품명이 들어 있으면 연결 |
| `doperecord` | 도프레코드 | LP, CD | 상품명에 아는 작품명이 들어 있으면 연결 |
| `lpland` | LP랜드 | LP, CD | 상품명에 아는 작품명이 들어 있으면 연결 |

일반 음반몰은 애니와 무관한 음반이 대부분이라, 넓은 카테고리에는 `require-work: true`를 걸어
**아는 작품과 맞는 상품만** 저장한다. 그래서 작품을 직접 알려주는 쇼핑몰(애니메이트, 피규어프레소)을 먼저 돈다.

쇼핑몰마다 표기가 아예 다른 작품("봇치더락" / "봇치 더 록!")은 `application.yml`의 `catalog.work-aliases`에 적어 하나로 묶는다.
분류명 끝의 "시리즈"("건담 시리즈")는 떼고 맞춘다.

작품명은 글자·숫자만 남긴 키로 맞춘다 ("하이큐 !!" = "하이큐!!"). "주술회전 사멸회유"처럼 부제가
붙은 표기는 이미 있는 작품으로 모은다.

### 크롤링 원칙

- 모든 요청은 `PoliteFetcher`를 거친다: robots.txt 준수, 호스트별 요청 간격(기본 1.5초, `Crawl-delay`가 더 길면 그 값).
- 목록 페이지만 읽고 상품명·가격·썸네일 주소·상품 링크만 저장한다. 이미지는 저장하지 않고 원본 주소를 건다.
- User-Agent는 봇임을 밝힌다 (`crawler.user-agent`).
- robots.txt가 막는 곳(알라딘, YES24, HMV 검색 목록, CDJapan 목록 API 등)은 크롤링 대상에서 뺐다. YES24는 Open API로 붙였다 (아래).
- 주의: 애니메이트 코리아 등 일부 쇼핑몰의 robots.txt는 일반 봇(`*`)은 허용하지만 `ClaudeBot`·`GPTBot` 같은
  AI 수집 봇은 막는다. 이 크롤러는 가격 비교용 봇이라 `*` 규칙을 따르지만, 수집한 데이터를 AI 학습에 쓰면 안 되고,
  서비스를 공개하기 전에 각 쇼핑몰 이용약관을 확인하거나 제휴(어필리에이트) 계약으로 바꾸는 편이 안전하다.

### 수집하지 못하는 곳 (2026-12 기준)

- **알라딘**: Open API가 2026-10-30에 종료됐고 robots.txt는 전면 차단이다.
- **SPAO 등 의류 콜라보**: 자사몰 robots.txt가 Googlebot 외 전면 차단이다.
- **네이버 쇼핑 검색 API**: 위 세 곳을 우회할 경로로 붙였다가 뺐다. 개발자센터에서 검색 API 키를 새로 발급받을 수 없다.

### YES24 Open API

크롤링 대신 [YES24 Open API](https://developers.yes24.com/docs)를 웹(`apps/web/src/lib/yes24.ts`)에서 직접 호출한다.

- 이용약관(제6조)이 응답을 모아 별도 DB를 만드는 것을 금지하고 일시적 캐싱만 허용한다. 그래서 **DB에 적재하지 않고**
  화면을 그릴 때 조회해 메모리에 몇 시간만 둔다 (`"use cache"` + `cacheLife("hours")`). 크롤러 쪽으로 옮겨 저장하면 안 된다.
- 데이터를 보여주는 화면에는 YES24 출처 표기와 상품 상세 링크가 있어야 한다 (`Yes24Shelf`가 붙인다).
- 기본키 한도는 하루 20,000건, 초당 10건. 작품 페이지 하나가 캐시가 없을 때 3건(도서·음반·영상), 발매 일정이 5건을 쓴다.
- 음반은 한글 작품명 검색이 약해 결과가 적다. 검색어와 무관한 결과가 섞여서 제목에 작품명이 든 것만 보여준다.

### 발매 월과 가격 이력

- 발매 월은 상품명에서 읽는다 (`ReleaseInfo`): "[예약상품/27년 1월]", "(27년 02월 발매)", "[27년2-3월입고]"(시작 월).
- 가챠 예약 상품은 "[예약/5월발매]"처럼 연도가 없어서, 지난달부터 열 달 뒤 사이의 해로 본다.
  연도가 없거나 "27년 상반기", "1분기" 같은 표기는 월을 정할 수 없어 일정에 넣지 않는다.
- 가격은 처음 확인했을 때와 바뀔 때만 `price_point`에 한 줄씩 쌓는다. 수집이 하루 한 번이라 하루 안의 변동은 잡지 못한다.

### 쇼핑몰 추가

- **Cafe24 쇼핑몰**: 코드 없이 `apps/api/src/main/resources/application.yml`의 `crawler.cafe24`에 항목만 추가.
- **그 밖**: `SiteCrawler`를 구현하고 (`FigureFarmCrawler`가 Cafe24가 아닌 쇼핑몰의 예) `CrawlerRegistry`에 등록. 파서는 네트워크와 분리해 고정 HTML로 테스트한다
  (`AnimateKoreaParserTest` 참고).

## 피규어 도감과 넨도로이드 필터

피규어 도감(`/figures`)은 쇼핑몰에서 수집한 피규어 상품을 **같은 피규어끼리 묶은 것**이다. 번호 있는 넨도로이드는
아래의 넨도 도감이 번호로 따로 묶으므로 여기서 뺀다. **넨도로이드 돌**(본체·의상 세트·부품)은 번호가 없어 넨도 도감에
들어갈 수 없으므로, 종류를 달리해 여기서 따로 묶고 `/figures?kind=doll`에서 본다. 피규어와는 섞어 묶지 않는다. 피규어 화면(`/figures/{id}`)에서 판매처별 가격을 견주고,
넨도로이드와 같은 방식으로 보유·찜·예약을 기록한다.

별도의 피규어 데이터베이스 없이 상품명만으로 묶는다(`apps/api/.../figure`). 크롤링이 끝날 때마다 다시 묶는다.

1. 상품명에서 쇼핑몰 꼬리표(입고 상태·입고 월·재판·한정), 제조사, 작품명을 떼고 띄어쓰기를 없앤다(`FigureTitle`).
2. 같은 작품에서 남은 이름이 똑같으면 한 피규어다. 한 쇼핑몰의 예약·입고·재판·예약금 상품이 여기서 모인다.
   이름이 같아도 가격이 1.6배 넘게 차이 나면 나눈다(짧은 이름을 여러 피규어가 같이 쓰는 경우).
3. 쇼핑몰이 서로 다른 묶음은 이름이 충분히 비슷하고, 버전 표기(숫자·스케일·알파벳 한 글자)가 같고, 가격 차이가
   1.5배 안이면 합친다. 비슷한 정도는 두 글자 조각이 겹치는 비율인데 "POP UP PARADE" 같은 흔한 조각은 가볍게 친다.

알려진 한계:

- 표기가 많이 다른 상품은 못 묶고, 이름이 거의 같은 다른 버전은 잘못 묶일 수 있다. 관리자로 로그인하면 피규어
  화면 아래 "묶음 고치기"에서 상품을 떼어내거나 다른 피규어로 옮길 수 있고, 그렇게 옮긴 상품은 다시 묶지 않는다.
- 지금 어느 쇼핑몰에서도 팔지 않는 예전 피규어는 없다. 팔다가 내려간 피규어는 목록에서 빠지지만 행과 기록은 남는다.
- 다시 묶어도 피규어 ID가 바뀌지 않게 예전 묶음을 이어 쓰지만, 묶음이 둘로 갈리면 기록은 한쪽에만 남는다.
  그래서 계정 백업에는 피규어 ID와 함께 이름·사진·작품명을 복사해 둔다(`figure_record`).

넨도로이드 상품은 "상품명에서 도감 번호를 찾았거나, 상품명에 '넨도로이드'가 들어 있는 것"으로 가린다. 피규어
종류 화면·검색·작품 화면의 상품 목록에는 **전체 / 넨도로이드만 / 넨도로이드 제외** 필터(`?nendo=only|exclude`)가 붙는다.

## 상품 목록 필터

작품·종류·검색 화면의 상품 목록은 장르, 피규어 분류, 제조사, 쇼핑몰, 가격대로 좁힐 수 있다 (`?genre=&cls=&maker=&shop=&min=&max=`). 쇼핑몰은 이 값들을 따로 알려 주지 않아서 대부분 우리가 읽어 낸 값이다.

- **제조사** (`Makers`): 피규어프레소의 `[제조사]` 꼬리표가 있으면 그것을, 없으면 상품명에 적힌 제조사 이름을, 그것도 없으면 제품 라인(POP UP PARADE → 굿스마일컴퍼니, 큐포스켓 → 반프레스토)으로 정한다. 굿즈·음반과 라인 이름이 없는 피규어는 제조사가 없다.
- **피규어 분류** (`FigureClass`): 넨도로이드 / 팝업 퍼레이드 / 스케일 / 경품 / 미니·트레이딩 / 액션·로봇. 상품명의 라인 이름과 `1/7` 같은 표기로 가른다. 가릴 수 없는 피규어는 분류가 없어서 분류를 고르면 목록에서 빠진다.
- **작품 장르** (`WorkGenre`): 애니메이션 / 게임 / 버튜버 / 만화·소설 / 특촬 / 영화·해외 / 기타. `work-genre-guess.tsv`는 작품명만 보고 추정해 만든 값이라 틀린 것이 섞여 있다. `/admin/works`에서 확인하고 고치며, 직접 정한 값은 추정값이 덮어쓰지 않는다. 새로 수집된 작품은 장르가 없으므로 같은 화면의 "장르 없음"에서 채운다.

제조사와 분류 규칙은 서버를 켤 때마다 모든 상품에 다시 적용한다.

## 가챠

상품명에 "가챠", "캡슐토이", "(캡슐)"이 있거나 쇼핑몰의 가챠 분류에 있는 상품은 종류를 가챠(`GACHA`)로 둔다. 랜덤 한 개와 세트는 가격을
견줄 수 없어서 구성(랜덤 1개 / 선택 1개 / 세트 / 식완)을 세부 분류로 함께 보여준다 (`GachaTitle`).

**가샤폰 공식 사이트(gashapon.jp)의 발매표는 수집하지 않는다.** 이용 조건이 자동화된 수단으로 정보를 가져가는 것을 금지한다.
타카라토미아츠도 정보와 사진의 무단 전재를 금지한다. 발매 일정은 국내 쇼핑몰의 예약 상품에서만 얻는다. (2026-12-27 확인)

## 배포

Docker 구성과 순서는 [deploy/README.md](deploy/README.md)에 있다.

## 넨도로이드 도감

번호가 붙은 넨도로이드 전체를 모은 도감(`/nendoroids`)과, 보유·찜·예약 기록(`/collection`).

- **정보 출처**: 굿스마일컴퍼니 공식 사이트의 상품 페이지(일본어 이름, 작품, 정가, 발매 월, 원형사, 대표 사진).
  사진은 저장하지 않고 공식 주소를 그대로 건다. 상세 화면에는 공식 페이지 링크를 단다.
- **번호 목록**: `apps/api/src/main/resources/nendoroid-index.csv`(번호, 공식 상품 ID, 사이트). 굿스마일컴퍼니 공식 사이트
  두 곳의 상품 목록에서 `python3 apps/api/scripts/collect_nendoroid_index.py`로 직접 모은다(요청 간격 때문에 15분쯤 걸린다).
  색인보다 새로운 번호는 매일 수집할 때 새 사이트의 최근 상품 목록에서 찾으므로, 스크립트는 빠진 번호를 채울 때만 다시 돌리면 된다.
  색인의 상품이 바뀐 번호는 다음 수집 때 공식 페이지를 다시 읽는다. 공식 목록에서 내려간 넨도로이드는 들어 있지 않다.
- **한글 이름**: 우리가 수집한 쇼핑몰 상품명("넨도로이드 No.407 마토이 류코")에서 번호로 맞춰 자동으로 채운다.
  파는 곳이 없어 못 찾은 것은 공식 일본어 이름과 작품명을 **번역한 값**(`nendoroid-korean-guess.tsv`)으로 채운다. 틀린 표기가
  섞여 있어 `/admin/nendoroids`의 "번역 검토"에서 확인·수정한다. 우선순위는 관리자가 적은 값, 쇼핑몰에서 맞춘 값, 번역 순이다.
  같은 번호의 쇼핑몰 상품은 상세 화면의 "국내 판매처"에 가격순으로 나온다.
- **수집**: 크롤링이 끝날 때마다 새 번호만 이어서 받는다. 처음 한 번은 약 3,000건이라 1시간 반쯤 걸리고, 중간에 꺼도 다음에 이어진다.

```bash
curl -X POST -H "X-Admin-Token: $CRAWLER_ADMIN_TOKEN" "localhost:8080/api/admin/nendoroids/sync"     # 수집 (?limit=50 으로 일부만)
curl -H "X-Admin-Token: $CRAWLER_ADMIN_TOKEN" "localhost:8080/api/admin/nendoroids/status"            # 진행 상황
curl -X POST -H "X-Admin-Token: $CRAWLER_ADMIN_TOKEN" "localhost:8080/api/admin/nendoroids/relink"   # 한글 이름·판매처 다시 맞추기
```

- **성별**: 남자·여자·기타(성별이 없거나 알 수 없거나 남녀가 함께 든 세트). 공식 페이지에 없는 정보라
  `apps/api/src/main/resources/nendoroid-gender-guess.csv`의 **추정값**으로 먼저 채운다. 이 파일은 캐릭터 이름과
  작품명만 보고 추정해 만든 것이라 틀린 값이 섞여 있다(다른 데이터베이스에서 옮겨 온 것이 아니다). 관리자는
  `/admin/nendoroids?fill=review`에서 추정값을 확인·수정하고, `?fill=gender`에서 비어 있는 것을 채운다. 관리자가
  정한 값은 추정값이 덮어쓰지 않고, 확인 전의 값은 상세 화면에 "(추정)"으로 표시한다.

알려진 한계: 공식 새 사이트(2024년 이후 상품)는 발매 월을 정적 HTML에 싣지 않아 비어 있다. 넨도로이드 돌 등 번호 없는 상품은 없다.
공식 페이지가 사라진 일부 DX판은 받지 못하고 매번 다시 시도한다.

### 관리자 화면

`ADMIN_KAKAO_IDS`에 든 카카오 계정으로 로그인하면(구글 로그인은 관리자가 될 수 없다) 위 메뉴에 "관리자"가 생긴다. `/admin`에 검토할 것의 목록과 남은 수가 있고,
넨도로이드 상세 화면 아래에서도 이름·작품명·성별을 바로 고칠 수 있다. 관리자가 아니면 이 화면들은 없는 페이지로 보인다.

### 기록과 백업용 로그인

기록(보유·찜·예약, 수량, 구매가, 구매일, 메모)은 **로그인 없이** 브라우저의 localStorage에 저장한다
(`apps/web/src/lib/records-store.ts`). 통계와 "내 컬렉션" 목록도 브라우저에 있는 기록으로 그린다.

로그인은 백업을 원할 때만 하는 선택 사항이다. 로그인해 있는 동안에는 `RecordSync`가 바뀐 기록을 계정에 올리고,
계정에 있는 기록을 받아 온다. 그래서 다른 기기에서 로그인하면 같은 기록이 보인다. 양쪽이 다르면 아직 올리지 않은
브라우저 쪽 변경이 이긴다.

카카오·구글 로그인은 라이브러리 없이 OAuth 인가 코드 흐름으로 처리한다 (`apps/web/src/lib/auth.ts`).
제공자에게서는 식별자와 별명만 받고 이메일은 받지 않는다. 세션은 서명한 쿠키 하나(30일)다.

제공자 콘솔에 등록할 리디렉션 주소: `{AUTH_URL}/auth/callback/kakao`, `{AUTH_URL}/auth/callback/google`.
카카오는 동의 항목에서 닉네임(`profile_nickname`)을 켜야 한다. 구글은 앱을 게시하기 전까지 테스트 사용자로
등록한 계정만 로그인할 수 있다.

백업은 Spring의 `/api/internal/**`에 저장한다. 이 API는 `X-Internal-Token`만 확인하므로 **외부에 노출하면 안 되고**,
웹 서버만 세션에서 확인한 사용자 ID로 호출한다.

## API

| 경로 | 설명 |
| --- | --- |
| `GET /api/works?q=&page=&size=` | 작품 목록 (상품 많은 순) |
| `GET /api/works/{id}` | 작품 + 종류별 상품 수 |
| `GET /api/types` | 종류별 상품 수 |
| `GET /api/products?workId=&type=&source=&q=&releaseMonth=&dropped=&nendoroid=&genre=&maker=&figureClass=&minPrice=&maxPrice=&sort=&page=&size=` | 상품 목록. `sort`: `latest`, `price_asc`, `price_desc`, `price_changed`. `releaseMonth`는 `2027-07` 형식, `dropped=true`는 최근 30일 안에 가격이 내린 상품 `nendoroid=true`는 넨도로이드 상품만, `false`는 넨도로이드를 뺀 나머지 |
| `GET /api/products/facets?workId=&type=` | 필터 선택지: 상품이 있는 제조사와 쇼핑몰, 상품 수 |
| `GET /api/works?q=&genre=&missingGenre=&guessedGenre=` 의 `genre` | 장르로 작품 좁히기. 뒤의 둘은 관리자 보정용 |
| `PUT /api/admin/works/{id}/genre` | 관리자: 작품 장르 지정 (`{"genre": "ANIME"}`, null이면 지움) |
| `GET /api/products/{id}` | 상품 + 가격 변동 이력 |
| `GET /api/releases?from=&gacha=` | 발매 월별 상품 수 (`from` 생략 시 이번 달부터, `gacha`는 true/false) |
| `GET /api/nendoroids?q=&workId=&gender=&missingKo=&missingGender=&guessedGender=&sort=&page=&size=` | 넨도로이드 목록. `sort`: `number_desc`, `number_asc`. `gender`: `MALE`, `FEMALE`, `OTHER` |
| `PUT /api/admin/nendoroids/{number}/gender` | 성별 적기(`{"gender": "FEMALE"}`), 지우기(`{"gender": null}`) (관리자 토큰) |
| `GET /api/nendoroids/{number}` | 넨도로이드 + 국내 판매처 |
| `GET /api/nendoroids/series` | 작품별 넨도로이드 수 |
| `PATCH /api/admin/nendoroids/{number}` | 한글 이름·작품 수정 (관리자) |
| `/api/internal/users/{id}/records` | 계정에 백업한 넨도로이드 기록 (내부 토큰) |
| `GET /api/figures?q=&workId=&kind=&sort=&page=&size=` | 피규어 목록(같은 피규어를 묶은 것). `kind`: `FIGURE`(기본), `NENDOROID_DOLL`. `sort`: `latest`, `price_asc`, `price_desc` |
| `GET /api/figures/{id}` | 피규어 + 판매처별 상품 |
| `POST /api/admin/figures/relink` | 피규어 다시 묶기 (관리자 토큰) |
| `PUT /api/admin/products/{id}/figure` | 상품을 다른 피규어로 옮기거나(`{"figureId": 12}`) 떼어내기(`{}`) (관리자 토큰) |
| `/api/internal/users/{id}/figure-records` | 계정에 백업한 피규어 기록 (내부 토큰) |

## 검사

```bash
pnpm test:api    # 파서·분류·API 테스트
pnpm lint:web && pnpm build:web
```
