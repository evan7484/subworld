package world.subculture.api.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import world.subculture.api.DbCleaner;
import world.subculture.api.catalog.CatalogIngestService;
import world.subculture.api.catalog.ProductRepository;
import world.subculture.api.catalog.ProductType;
import world.subculture.api.crawl.CrawledProduct;
import world.subculture.api.view.ProductView;
import world.subculture.api.view.ProductViewRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ViewApiTest {

	@Autowired
	MockMvc mvc;

	@Autowired
	CatalogIngestService ingest;

	@Autowired
	ProductRepository products;

	@Autowired
	ProductViewRepository views;

	@Autowired
	DbCleaner db;

	@BeforeEach
	void seed() {
		db.clear();
		for (String id : new String[] { "a", "b", "c" }) {
			ingest.ingest("shop", new CrawledProduct(id, "상품 " + id, ProductType.GOODS, null, 1000, null,
					"https://shop/" + id, "봇치 더 록!"));
		}
	}

	private long id(String externalId) {
		return products.findBySourceAndExternalId("shop", externalId).orElseThrow().getId();
	}

	private void view(long product, String client) throws Exception {
		mvc.perform(post("/api/internal/products/" + product + "/view").header("X-Internal-Token", "test-internal")
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"client\":\"" + client + "\"}")).andExpect(status().isNoContent());
	}

	@Test
	void sortsByViewsCountingEachPersonOnceADay() throws Exception {
		view(id("a"), "1");
		view(id("a"), "2");
		for (int i = 0; i < 5; i++) {
			view(id("b"), "1");
		}
		mvc.perform(get("/api/products/" + id("a"))).andExpect(jsonPath("$.views").value(2));
		mvc.perform(get("/api/products/" + id("b"))).andExpect(jsonPath("$.views").value(1));
		mvc.perform(get("/api/products/" + id("c"))).andExpect(jsonPath("$.views").value(0));
		mvc.perform(get("/api/products").param("sort", "popular").param("q", "상품"))
			.andExpect(jsonPath("$.totalItems").value(3))
			.andExpect(jsonPath("$.items[0].title").value("상품 a"))
			.andExpect(jsonPath("$.items[1].title").value("상품 b"))
			.andExpect(jsonPath("$.items[2].title").value("상품 c"));
		mvc.perform(get("/api/products").param("sort", "popular").param("size", "1").param("page", "3"))
			.andExpect(jsonPath("$.items[0].title").value("상품 c"));
	}

	@Test
	void ignoresUnknownProductsAndStrangers() throws Exception {
		view(987654, "1");
		assertThat(views.count()).isZero();
		mvc.perform(post("/api/internal/products/1/view").contentType(MediaType.APPLICATION_JSON).content("{\"client\":\"1\"}"))
			.andExpect(status().isUnauthorized());
	}

	@Test
	void recentViewsWeighMore() {
		Instant now = Instant.parse("2027-03-01T00:00:00Z");
		ProductView old = new ProductView(1L);
		ProductView recent = new ProductView(2L);
		for (int i = 0; i < 3; i++) {
			old.add(now.minus(Duration.ofDays(28)));
		}
		recent.add(now);
		// 28일 전의 세 번은 지금의 3/4번이다.
		assertThat(recent.getHeat()).isGreaterThan(old.getHeat());
		old.add(now.minus(Duration.ofDays(28)));
		old.add(now.minus(Duration.ofDays(28)));
		assertThat(old.getHeat()).isGreaterThan(recent.getHeat());
		assertThat(old.getViews()).isEqualTo(5);
	}
}
