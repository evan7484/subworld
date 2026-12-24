package world.subculture.api.web;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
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
	ProductRepository products;

	@Autowired
	WorkRepository works;

	@BeforeEach
	void seed() {
		products.deleteAll();
		works.deleteAll();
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
	void adminApiRequiresToken() throws Exception {
		mvc.perform(post("/api/admin/crawl")).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/admin/crawl/runs").header("X-Admin-Token", "wrong")).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/admin/crawl/runs").header("X-Admin-Token", "test-token")).andExpect(status().isOk());
	}
}
