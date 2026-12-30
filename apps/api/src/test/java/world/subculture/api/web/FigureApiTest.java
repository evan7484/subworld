package world.subculture.api.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import world.subculture.api.catalog.CatalogIngestService;
import world.subculture.api.catalog.ProductRepository;
import world.subculture.api.catalog.ProductType;
import world.subculture.api.crawl.CrawledProduct;
import world.subculture.api.figure.FigureLinker;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FigureApiTest {

	@Autowired
	MockMvc mvc;

	@Autowired
	CatalogIngestService ingest;

	@Autowired
	ProductRepository products;

	@Autowired
	FigureLinker linker;

	@Autowired
	world.subculture.api.DbCleaner db;

	@BeforeEach
	void seed() {
		db.clear();
		figure("figurepresso", "a", "[입고완료] 고토 히토리 1/7", 210000);
		figure("figurepresso", "a2", "고토 히토리 1/7 (재판)", 198000);
		figure("figurepresso", "b", "이지치 니지카 1/7", 190000);
		figure("figurepresso", "n", "넨도로이드 No.2069 고토 히토리", 60000);
		figure("figurepresso", "d", "넨도로이드 돌 고토 히토리", 85000);
		figure("figurepresso", "d2", "[입고완료][굿스마일컴퍼니] 넨도로이드 돌 고토 히토리 (재판)", 88000);
		figure("figurepresso", "part", "넨도로이드 모어 얼굴 파츠", 9000);
		ingest.ingest("figurepresso", new CrawledProduct("g", "고토 히토리 아크릴 스탠드", ProductType.GOODS, "아크릴", 12000,
				null, "https://shop/g", "봇치 더 록!"));
		ingest.finishCrawl();
		linker.relink();
	}

	private void figure(String source, String id, String title, int price) {
		ingest.ingest(source, new CrawledProduct(id, title, ProductType.FIGURE, null, price, "https://img/" + id,
				"https://shop/" + id, "봇치 더 록!"));
	}

	private long productId(String externalId) {
		return products.findBySourceAndExternalId("figurepresso", externalId).orElseThrow().getId();
	}

	private long figureOf(String externalId) {
		return products.findBySourceAndExternalId("figurepresso", externalId).orElseThrow().getFigure().getId();
	}

	@Test
	void batchKeepsOrderAndSkipsUnknown() throws Exception {
		long a = figureOf("a");
		long b = figureOf("b");
		mvc.perform(get("/api/figures/batch").param("ids", b + ",999999," + a))
			.andExpect(jsonPath("$.length()").value(2))
			.andExpect(jsonPath("$[0].id").value(b))
			.andExpect(jsonPath("$[1].id").value(a));
	}

	@Test
	void searchIgnoresSpaces() throws Exception {
		for (String q : new String[] { "고토히토리", "고토 히토리", "고 토히 토리" }) {
			mvc.perform(get("/api/products").param("q", q)).andExpect(jsonPath("$.totalItems").value(6));
			mvc.perform(get("/api/figures").param("q", q)).andExpect(jsonPath("$.totalItems").value(1));
		}
		mvc.perform(get("/api/figures").param("q", "봇치더록")).andExpect(jsonPath("$.totalItems").value(2));
		mvc.perform(get("/api/works").param("q", "봇치더록")).andExpect(jsonPath("$.totalItems").value(1));
		mvc.perform(get("/api/products").param("q", "히토리고토")).andExpect(jsonPath("$.totalItems").value(0));
		mvc.perform(get("/api/products").param("q", " % ")).andExpect(jsonPath("$.totalItems").value(8));
	}

	@Test
	void groupsListingsOfTheSameFigureAndLeavesNendoroidsOut() throws Exception {
		mvc.perform(get("/api/figures").param("sort", "price_asc"))
			.andExpect(jsonPath("$.totalItems").value(2))
			.andExpect(jsonPath("$.items[0].name").value("이지치 니지카 1/7"))
			.andExpect(jsonPath("$.items[1].name").value("고토 히토리 1/7"))
			.andExpect(jsonPath("$.items[1].minPrice").value(198000))
			.andExpect(jsonPath("$.items[1].offerCount").value(2))
			.andExpect(jsonPath("$.items[1].shopCount").value(1))
			.andExpect(jsonPath("$.items[1].work.title").value("봇치 더 록!"));
		// 어느 상품의 표기로 찾아도 나온다.
		mvc.perform(get("/api/figures").param("q", "재판")).andExpect(jsonPath("$.totalItems").value(1));
		mvc.perform(get("/api/figures").param("sort", "bogus")).andExpect(status().isBadRequest());

		mvc.perform(get("/api/figures/" + figureOf("a")))
			.andExpect(jsonPath("$.offers.length()").value(2))
			.andExpect(jsonPath("$.offers[0].price").value(198000));
		mvc.perform(get("/api/products/" + productId("a"))).andExpect(jsonPath("$.product.figureId").value(figureOf("a")));
		mvc.perform(get("/api/products/" + productId("n"))).andExpect(jsonPath("$.product.figureId").doesNotExist());
		mvc.perform(get("/api/products/" + productId("g"))).andExpect(jsonPath("$.product.figureId").doesNotExist());
		mvc.perform(get("/api/products/" + productId("part"))).andExpect(jsonPath("$.product.figureId").doesNotExist());
	}

	@Test
	void comparesPricesOnlyWhereItCanBeBought() throws Exception {
		CrawledProduct cheap = new CrawledProduct("a2", "고토 히토리 1/7 (재판)", ProductType.FIGURE, null, 198000,
				"https://img/a2", "https://shop/a2", "봇치 더 록!");
		CrawledProduct other = new CrawledProduct("a", "[입고완료] 고토 히토리 1/7", ProductType.FIGURE, null, 210000,
				"https://img/a", "https://shop/a", "봇치 더 록!");
		String path = "/api/figures/" + figureOf("a");

		ingest.ingest("figurepresso", cheap.withSoldOut(true));
		linker.relink();
		mvc.perform(get(path))
			.andExpect(jsonPath("$.figure.minPrice").value(210000))
			.andExpect(jsonPath("$.figure.soldOut").value(false))
			.andExpect(jsonPath("$.offers[0].price").value(210000))
			.andExpect(jsonPath("$.offers[1].soldOut").value(true));

		ingest.ingest("figurepresso", other.withSoldOut(true));
		linker.relink();
		mvc.perform(get(path))
			.andExpect(jsonPath("$.figure.minPrice").value(198000))
			.andExpect(jsonPath("$.figure.soldOut").value(true));
	}

	@Test
	void nendoroidDollsAreAKindOfTheirOwn() throws Exception {
		mvc.perform(get("/api/figures").param("kind", "NENDOROID_DOLL"))
			.andExpect(jsonPath("$.totalItems").value(1))
			.andExpect(jsonPath("$.items[0].kind").value("NENDOROID_DOLL"))
			.andExpect(jsonPath("$.items[0].name").value("넨도로이드 돌 고토 히토리"))
			.andExpect(jsonPath("$.items[0].offerCount").value(2));
		mvc.perform(get("/api/figures").param("q", "히토리"))
			.andExpect(jsonPath("$.totalItems").value(1))
			.andExpect(jsonPath("$.items[0].kind").value("FIGURE"));
		mvc.perform(get("/api/products/" + productId("d"))).andExpect(jsonPath("$.product.figureId").value(figureOf("d")));
		mvc.perform(get("/api/figures").param("kind", "bogus")).andExpect(status().isBadRequest());
	}

	@Test
	void regroupingKeepsFigureIds() throws Exception {
		long before = figureOf("a");
		figure("figurepresso", "a3", "[27년5월입고] 고토 히토리 1/7", 205000);
		linker.relink();
		org.assertj.core.api.Assertions.assertThat(figureOf("a")).isEqualTo(before);
		org.assertj.core.api.Assertions.assertThat(figureOf("a3")).isEqualTo(before);
	}

	@Test
	void adminCanSplitAndMoveAndItSurvivesRegrouping() throws Exception {
		long original = figureOf("a");
		String path = "/api/admin/products/" + productId("a2") + "/figure";
		mvc.perform(put(path).contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isUnauthorized());

		// 떼어내기
		mvc.perform(put(path).header("X-Admin-Token", "test-token").contentType(MediaType.APPLICATION_JSON).content("{}"))
			.andExpect(jsonPath("$.offers.length()").value(1))
			.andExpect(jsonPath("$.figure.name").value("고토 히토리 1/7 (재판)"));
		long split = figureOf("a2");
		org.assertj.core.api.Assertions.assertThat(split).isNotEqualTo(original);
		mvc.perform(get("/api/figures/" + original)).andExpect(jsonPath("$.figure.offerCount").value(1));

		mvc.perform(post("/api/admin/figures/relink").header("X-Admin-Token", "test-token"))
			.andExpect(jsonPath("$.figures").value(3));
		org.assertj.core.api.Assertions.assertThat(figureOf("a2")).isEqualTo(split);

		// 다른 피규어로 옮기기
		mvc.perform(put(path).header("X-Admin-Token", "test-token")
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"figureId\":" + figureOf("b") + "}")).andExpect(jsonPath("$.offers.length()").value(2));
		mvc.perform(put(path).header("X-Admin-Token", "test-token")
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"figureId\":987654}")).andExpect(status().isBadRequest());
	}

}
