package world.subculture.api.web;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import world.subculture.api.catalog.CatalogIngestService;
import world.subculture.api.catalog.ProductRepository;
import world.subculture.api.catalog.ProductType;
import world.subculture.api.catalog.WorkRepository;
import world.subculture.api.crawl.CrawledProduct;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CatalogApiTest {

	@Autowired
	MockMvc mvc;

	@Autowired
	CatalogIngestService ingest;

	@Autowired
	world.subculture.api.catalog.WorkCovers covers;

	@Autowired
	ProductRepository products;

	@Autowired
	WorkRepository works;

	@Autowired
	world.subculture.api.DbCleaner db;

	@BeforeEach
	void seed() {
		db.clear();
		ingest.ingest("animate-kr", new CrawledProduct("1", "봇치 더 록! 캔뱃지", ProductType.GOODS, "뱃지", 5000,
				"http://img/1.jpg", "https://shop/1", "봇치 더 록!"));
		ingest.ingest("animate-kr", new CrawledProduct("2", "결속 밴드 앨범", ProductType.CD, null, 33000, null,
				"https://shop/2", "봇치 더 록!"));
		// 작품명을 모르는 쇼핑몰 상품: 상품명으로 작품에 연결된다.
		ingest.ingest("doperecord", new CrawledProduct("9", "봇치 더 록! OST [2LP]", ProductType.LP, null, 89000, null,
				"https://lp/9", null));
		ingest.ingest("doperecord", new CrawledProduct("10", "화양연화 OST LP", ProductType.LP, null, 90000, null,
				"https://lp/10", null));
		ingest.finishCrawl();
	}

	@Test
	void groupsProductsByWorkAcrossShops() throws Exception {
		mvc.perform(get("/api/works"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.items", hasSize(1)))
			.andExpect(jsonPath("$.items[0].title").value("봇치 더 록!"))
			.andExpect(jsonPath("$.items[0].productCount").value(3))
			.andExpect(jsonPath("$.items[0].imageUrl").value("http://img/1.jpg"));

		long workId = works.findAll().get(0).getId();
		mvc.perform(get("/api/works/" + workId))
			.andExpect(jsonPath("$.types[?(@.type=='LP')].count").value(1))
			.andExpect(jsonPath("$.types[?(@.type=='FIGURE')].count").value(0));
		mvc.perform(get("/api/products").param("workId", String.valueOf(workId)).param("type", "LP"))
			.andExpect(jsonPath("$.totalItems").value(1))
			.andExpect(jsonPath("$.items[0].productUrl").value("https://lp/9"))
			.andExpect(jsonPath("$.items[0].source.name").value("도프레코드"));
	}

	@Test
	void subtitledWorkNameJoinsExistingWork() throws Exception {
		ingest.ingest("figurepresso", new CrawledProduct("7", "넨도로이드 고토 히토리", ProductType.FIGURE, null, 60000, null,
				"https://fig/7", "봇치 더 록! 극장판"));
		ingest.finishCrawl();

		mvc.perform(get("/api/works"))
			.andExpect(jsonPath("$.items", hasSize(1)))
			.andExpect(jsonPath("$.items[0].productCount").value(4));
	}

	@Test
	void requireWorkSkipsProductsThatMatchNoWork() throws Exception {
		ingest.ingest("lpland", new CrawledProduct("1", "조용필 베스트 LP", ProductType.LP, null, 40000, null,
				"https://lp/a", null, true));
		ingest.ingest("lpland", new CrawledProduct("2", "봇치 더 록! 결속 밴드 LP", ProductType.LP, null, 70000, null,
				"https://lp/b", null, true));

		// 예전에 잘못 연결돼 들어온 상품이 다음 수집에서 작품과 안 맞으면 지워진다.
		ingest.ingest("lpland", new CrawledProduct("3", "봇치 더 록! LP", ProductType.LP, null, 1, null, "https://lp/c",
				null, true));
		ingest.ingest("lpland", new CrawledProduct("3", "서태지 2집 LP", ProductType.LP, null, 1, null, "https://lp/c",
				null, true));

		mvc.perform(get("/api/products").param("source", "lpland"))
			.andExpect(jsonPath("$.totalItems").value(1))
			.andExpect(jsonPath("$.items[0].work.title").value("봇치 더 록!"));
	}

	@Test
	void aliasAndSeriesSuffixJoinTheSameWork() throws Exception {
		// "봇치더락"은 설정의 다른 표기, "... 시리즈"는 쇼핑몰 분류에만 붙는 꼬리말.
		ingest.ingest("maniahouse", new CrawledProduct("m1", "넨도로이드 고토 히토리", ProductType.FIGURE, null, 60000, null,
				"https://m/1", "봇치더락"));
		ingest.ingest("comics-art", new CrawledProduct("c1", "봇치더락 아크릴 스탠드 키타", ProductType.GOODS, null, 15000, null,
				"https://c/1", null));
		ingest.ingest("figurefarm", new CrawledProduct("f1", "RG 건담", ProductType.FIGURE, null, 30000, null,
				"https://f/1", "건담 시리즈"));
		ingest.ingest("maniahouse", new CrawledProduct("m2", "MG 건담", ProductType.FIGURE, null, 50000, null,
				"https://m/2", "건담"));
		ingest.finishCrawl();

		mvc.perform(get("/api/works").param("size", "10"))
			.andExpect(jsonPath("$.items", hasSize(2)))
			.andExpect(jsonPath("$.items[0].title").value("봇치 더 록!"))
			.andExpect(jsonPath("$.items[0].productCount").value(5))
			.andExpect(jsonPath("$.items[1].title").value("건담"))
			.andExpect(jsonPath("$.items[1].productCount").value(2));
	}

	@Test
	void nendoroidFilterSplitsFiguresFromNendoroids() throws Exception {
		ingest.ingest("figurepresso", new CrawledProduct("n1", "봇치 더 록! 넨도로이드 No.2069 고토 히토리",
				ProductType.FIGURE, null, 60000, null, "https://fp/n1", "봇치 더 록!"));
		ingest.ingest("figurepresso", new CrawledProduct("n2", "넨도로이드 돌 의상 세트", ProductType.FIGURE, null,
				30000, null, "https://fp/n2", null));
		ingest.ingest("figurepresso", new CrawledProduct("s1", "봇치 더 록! 고토 히토리 1/7 스케일", ProductType.FIGURE,
				null, 210000, null, "https://fp/s1", "봇치 더 록!"));
		ingest.finishCrawl();

		mvc.perform(get("/api/products").param("type", "FIGURE").param("nendoroid", "true"))
			.andExpect(jsonPath("$.totalItems").value(2))
			.andExpect(jsonPath("$.items[*].nendoroid", org.hamcrest.Matchers.everyItem(org.hamcrest.Matchers.is(true))));
		mvc.perform(get("/api/products").param("type", "FIGURE").param("nendoroid", "false"))
			.andExpect(jsonPath("$.totalItems").value(1))
			.andExpect(jsonPath("$.items[0].title").value("봇치 더 록! 고토 히토리 1/7 스케일"))
			.andExpect(jsonPath("$.items[0].nendoroid").value(false));
		mvc.perform(get("/api/products").param("type", "FIGURE")).andExpect(jsonPath("$.totalItems").value(3));
	}

	@Test
	void filtersByMakerFigureClassShopPriceAndGenre() throws Exception {
		ingest.ingest("figurepresso", new CrawledProduct("p1", "POP UP PARADE 고토 히토리", ProductType.FIGURE, null,
				50000, null, "https://fp/p1", "봇치 더 록!"));
		ingest.ingest("figurepresso", new CrawledProduct("p2", "고토 히토리 1/7", ProductType.FIGURE, null, 210000, null,
				"https://fp/p2", "봇치 더 록!", "알터", false));
		ingest.ingest("comics-art", new CrawledProduct("p3", "타이토 (TAITO) 봇치 더 록! Coreful 피규어 이지치 니지카",
				ProductType.FIGURE, null, 27000, null, "https://ca/p3", "봇치 더 록!"));
		ingest.ingest("comics-art", new CrawledProduct("p4", "이름 모를 피규어", ProductType.FIGURE, null, 99000, null,
				"https://ca/p4", null));
		ingest.finishCrawl();

		mvc.perform(get("/api/products").param("maker", "굿스마일컴퍼니"))
			.andExpect(jsonPath("$.totalItems").value(1))
			.andExpect(jsonPath("$.items[0].figureClass").value("POP_UP_PARADE"));
		mvc.perform(get("/api/products").param("maker", "알터"))
			.andExpect(jsonPath("$.totalItems").value(1))
			.andExpect(jsonPath("$.items[0].figureClass").value("SCALE"));
		mvc.perform(get("/api/products").param("figureClass", "PRIZE"))
			.andExpect(jsonPath("$.totalItems").value(1))
			.andExpect(jsonPath("$.items[0].maker").value("타이토"));
		mvc.perform(get("/api/products").param("source", "comics-art").param("type", "FIGURE"))
			.andExpect(jsonPath("$.totalItems").value(2));
		mvc.perform(get("/api/products").param("type", "FIGURE").param("minPrice", "30000").param("maxPrice", "100000"))
			.andExpect(jsonPath("$.totalItems").value(2));
		// 가격을 모르는 상품은 가격 조건을 주면 빠진다. 작품 없는 상품은 조건이 없으면 그대로 나온다.
		mvc.perform(get("/api/products").param("q", "이름 모를")).andExpect(jsonPath("$.totalItems").value(1));

		mvc.perform(get("/api/products/facets").param("type", "FIGURE"))
			.andExpect(jsonPath("$.makers[?(@.value=='타이토')].count").value(1))
			.andExpect(jsonPath("$.sources[?(@.value=='comics-art')].count").value(2));

		// 장르는 작품에 붙는다.
		long workId = works.findAll().stream().filter(w -> w.getTitle().equals("봇치 더 록!")).findFirst().orElseThrow().getId();
		mvc.perform(get("/api/products").param("genre", "ANIME")).andExpect(jsonPath("$.totalItems").value(0));
		mvc.perform(put("/api/admin/works/" + workId + "/genre").contentType(MediaType.APPLICATION_JSON)
			.content("{\"genre\":\"ANIME\"}")).andExpect(status().isUnauthorized());
		mvc.perform(put("/api/admin/works/" + workId + "/genre").header("X-Admin-Token", "test-token")
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"genre\":\"ANIME\"}"))
			.andExpect(jsonPath("$.genre").value("ANIME"))
			.andExpect(jsonPath("$.genreGuessed").value(false));
		mvc.perform(get("/api/products").param("genre", "ANIME").param("type", "FIGURE"))
			.andExpect(jsonPath("$.totalItems").value(3));
		mvc.perform(get("/api/works").param("genre", "ANIME")).andExpect(jsonPath("$.totalItems").value(1));
		mvc.perform(get("/api/works").param("genre", "GAME")).andExpect(jsonPath("$.totalItems").value(0));
		mvc.perform(get("/api/products").param("genre", "bogus")).andExpect(status().isBadRequest());
	}

	@Test
	void prefersFigurePhotosForWorkCoversUnlessAdminPicksOne() throws Exception {
		ingest.ingest("comics-art", new CrawledProduct("c1", "봇치 더 록! 미니피규어 6개입 BOX", ProductType.FIGURE, null, 60000,
				"http://img/mini.jpg", "https://ca/c1", "봇치 더 록!"));
		ingest.ingest("comics-art", new CrawledProduct("c2", "고토 히토리 1/7", ProductType.FIGURE, null, 210000,
				"http://img/scale.jpg", "https://ca/c2", "봇치 더 록!"));
		ingest.finishCrawl();
		covers.refresh();
		long workId = works.findAll().get(0).getId();
		mvc.perform(get("/api/works/" + workId))
			.andExpect(jsonPath("$.imageUrl").value("http://img/scale.jpg"))
			.andExpect(jsonPath("$.imageManual").value(false));

		// 번호가 있는 넨도로이드가 있으면 그중 번호가 빠른 것
		for (String number : new String[] { "2000", "999" }) {
			ingest.ingest("comics-art", new CrawledProduct("n" + number, "넨도로이드 " + number + " 봇치 더 록!",
					ProductType.FIGURE, null, 60000, "http://img/" + number + ".jpg", "https://ca/n" + number, "봇치 더 록!"));
			var nendoroid = products.findBySourceAndExternalId("comics-art", "n" + number).orElseThrow();
			nendoroid.setNendoroidNumber(number);
			products.save(nendoroid);
		}
		covers.refresh();
		mvc.perform(get("/api/works/" + workId)).andExpect(jsonPath("$.imageUrl").value("http://img/999.jpg"));

		String path = "/api/admin/works/" + workId + "/image";
		long badge = products.findBySourceAndExternalId("animate-kr", "1").orElseThrow().getId();
		long unrelated = products.findBySourceAndExternalId("doperecord", "10").orElseThrow().getId();
		mvc.perform(put(path).contentType(MediaType.APPLICATION_JSON).content("{\"productId\":" + badge + "}"))
			.andExpect(status().isUnauthorized());
		mvc.perform(put(path).header("X-Admin-Token", "test-token").contentType(MediaType.APPLICATION_JSON)
			.content("{\"productId\":" + unrelated + "}")).andExpect(status().isBadRequest());
		mvc.perform(put(path).header("X-Admin-Token", "test-token").contentType(MediaType.APPLICATION_JSON)
			.content("{\"productId\":" + badge + "}")).andExpect(jsonPath("$.imageUrl").value("http://img/1.jpg"));
		covers.refresh();
		mvc.perform(get("/api/works/" + workId))
			.andExpect(jsonPath("$.imageUrl").value("http://img/1.jpg"))
			.andExpect(jsonPath("$.imageManual").value(true));

		mvc.perform(put(path).header("X-Admin-Token", "test-token").contentType(MediaType.APPLICATION_JSON)
			.content("{\"productId\":null}")).andExpect(jsonPath("$.imageUrl").value("http://img/999.jpg"));
	}

	@Test
	void filtersByTypeAndSortsByPrice() throws Exception {
		mvc.perform(get("/api/products").param("type", "LP").param("sort", "price_desc"))
			.andExpect(jsonPath("$.totalItems").value(2))
			.andExpect(jsonPath("$.items[0].price").value(90000))
			.andExpect(jsonPath("$.items[0].work").doesNotExist());
		mvc.perform(get("/api/products").param("q", "앨범")).andExpect(jsonPath("$.totalItems").value(1));
		mvc.perform(get("/api/products").param("sort", "bogus")).andExpect(status().isBadRequest());
		mvc.perform(get("/api/types")).andExpect(jsonPath("$[?(@.type=='LP')].count").value(2));
	}

	@Test
	void reingestingUpdatesInsteadOfDuplicating() throws Exception {
		ingest.ingest("animate-kr", new CrawledProduct("1", "봇치 더 록! 캔뱃지", ProductType.GOODS, "뱃지", 5500,
				"http://img/1.jpg", "https://shop/1", "봇치 더 록!"));

		mvc.perform(get("/api/products").param("source", "animate-kr").param("sort", "price_asc"))
			.andExpect(jsonPath("$.totalItems").value(2))
			.andExpect(jsonPath("$.items[0].price").value(5500));
	}

	@Test
	void recordsPriceHistoryAndListsDrops() throws Exception {
		// 같은 가격으로 다시 수집되면 기록이 늘지 않고, 내려가면 이전 가격과 함께 "가격 내린 상품"에 잡힌다.
		ingest.ingest("animate-kr", new CrawledProduct("2", "결속 밴드 앨범", ProductType.CD, null, 33000, null,
				"https://shop/2", "봇치 더 록!"));
		ingest.ingest("animate-kr", new CrawledProduct("2", "결속 밴드 앨범", ProductType.CD, null, 29000, null,
				"https://shop/2", "봇치 더 록!"));
		// 오른 가격은 이력에는 남지만 인하 목록에는 안 나온다.
		ingest.ingest("animate-kr", new CrawledProduct("1", "봇치 더 록! 캔뱃지", ProductType.GOODS, "뱃지", 6000,
				"http://img/1.jpg", "https://shop/1", "봇치 더 록!"));

		mvc.perform(get("/api/products").param("dropped", "true").param("sort", "price_changed"))
			.andExpect(jsonPath("$.totalItems").value(1))
			.andExpect(jsonPath("$.items[0].price").value(29000))
			.andExpect(jsonPath("$.items[0].previousPrice").value(33000));

		long id = products.findBySourceAndExternalId("animate-kr", "2").orElseThrow().getId();
		mvc.perform(get("/api/products/" + id))
			.andExpect(jsonPath("$.product.title").value("결속 밴드 앨범"))
			.andExpect(jsonPath("$.prices", hasSize(2)))
			.andExpect(jsonPath("$.prices[0].price").value(33000))
			.andExpect(jsonPath("$.prices[1].price").value(29000));
		mvc.perform(get("/api/products/999999")).andExpect(status().isNotFound());
	}

	@Test
	void groupsPreordersByReleaseMonth() throws Exception {
		ingest.ingest("figurepresso", new CrawledProduct("r1", "[예약상품/28년 1월] 넨도로이드 고토 히토리",
				ProductType.FIGURE, null, 60000, null, "https://fig/r1", "봇치 더 록!"));
		ingest.ingest("figurepresso", new CrawledProduct("r2", "[28년 02월 발매] 팝업 퍼레이드 키타 이쿠요",
				ProductType.FIGURE, null, 50000, null, "https://fig/r2", "봇치 더 록!"));

		mvc.perform(get("/api/releases").param("from", "2028-01"))
			.andExpect(jsonPath("$", hasSize(2)))
			.andExpect(jsonPath("$[0].month").value("2028-01"))
			.andExpect(jsonPath("$[0].count").value(1));
		mvc.perform(get("/api/products").param("releaseMonth", "2028-01"))
			.andExpect(jsonPath("$.totalItems").value(1))
			.andExpect(jsonPath("$.items[0].preorder").value(true))
			.andExpect(jsonPath("$.items[0].releaseMonth").value("2028-01"));
		mvc.perform(get("/api/products").param("releaseMonth", "bogus")).andExpect(status().isBadRequest());
	}

	@Test
	void placeholderPriceIsUnknown() throws Exception {
		ingest.ingest("comics-art", new CrawledProduct("s1", "품절된 캡슐토이", ProductType.GACHA, null, 1, null,
				"https://c/1", null));

		mvc.perform(get("/api/products").param("type", "GACHA"))
			.andExpect(jsonPath("$.items[0].price").value(org.hamcrest.Matchers.nullValue()));
	}

	@Test
	void gachaHasItsOwnReleaseCalendar() throws Exception {
		java.time.YearMonth next = java.time.YearMonth.now(java.time.ZoneId.of("Asia/Seoul")).plusMonths(1);
		ingest.ingest("gacha-shop", new CrawledProduct("g1", "[풀세트/예약/" + next.getMonthValue() + "월발매] 봇치 더 록! 일본 가챠",
				ProductType.GACHA, "세트", 46000, null, "https://g/1", null));

		mvc.perform(get("/api/releases").param("gacha", "true"))
			.andExpect(jsonPath("$", hasSize(1)))
			.andExpect(jsonPath("$[0].month").value(next.toString()));
		mvc.perform(get("/api/releases").param("gacha", "false")).andExpect(jsonPath("$", hasSize(0)));
		mvc.perform(get("/api/products").param("releaseMonth", next.toString()).param("gacha", "true"))
			.andExpect(jsonPath("$.totalItems").value(1))
			.andExpect(jsonPath("$.items[0].typeLabel").value("가챠"))
			.andExpect(jsonPath("$.items[0].subCategory").value("세트"));
		mvc.perform(get("/api/products").param("gacha", "false")).andExpect(jsonPath("$.totalItems").value(4));
	}

	@Test
	void adminApiRequiresToken() throws Exception {
		mvc.perform(post("/api/admin/crawl")).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/admin/crawl/runs").header("X-Admin-Token", "wrong")).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/admin/crawl/runs").header("X-Admin-Token", "test-token")).andExpect(status().isOk());
	}
}
