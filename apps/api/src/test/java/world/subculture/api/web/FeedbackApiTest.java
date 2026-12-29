package world.subculture.api.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import world.subculture.api.DbCleaner;
import world.subculture.api.catalog.CatalogIngestService;
import world.subculture.api.catalog.ProductRepository;
import world.subculture.api.catalog.ProductType;
import world.subculture.api.crawl.CrawledProduct;
import world.subculture.api.feedback.FeedbackRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FeedbackApiTest {

	private static final String BASE = "/api/internal/feedback";

	private static int clients;

	@Autowired
	MockMvc mvc;

	@Autowired
	CatalogIngestService ingest;

	@Autowired
	ProductRepository products;

	@Autowired
	FeedbackRepository feedback;

	@Autowired
	DbCleaner db;

	private long productId;

	/** 횟수 제한이 다른 테스트에 번지지 않게 테스트마다 다른 사람이 보낸다. */
	private String client;

	@BeforeEach
	void seed() {
		db.clear();
		ingest.ingest("shop", new CrawledProduct("1", "고토 히토리 1/7", ProductType.FIGURE, null, 10000, null,
				"https://shop/1", "봇치 더 록!"));
		productId = products.findAll().getFirst().getId();
		client = "client" + clients++;
	}

	private static MockHttpServletRequestBuilder internal(MockHttpServletRequestBuilder request) {
		return request.header("X-Internal-Token", "test-internal").contentType(MediaType.APPLICATION_JSON);
	}

	private int submit(String fields) throws Exception {
		return mvc.perform(internal(post(BASE)).content("{\"client\":\"" + client + "\"," + fields + "}"))
			.andReturn()
			.getResponse()
			.getStatus();
	}

	@Test
	void storesAndHandlesReports() throws Exception {
		assertThat(submit("\"kind\":\"PRODUCT\",\"reason\":\"PRICE\",\"productId\":" + productId)).isEqualTo(204);
		assertThat(submit("\"kind\":\"BUG\",\"message\":\" 검색이 안 돼요 \",\"page\":\"/search\",\"browser\":\"Chrome\""))
			.isEqualTo(204);
		assertThat(submit("\"kind\":\"SUGGESTION\",\"message\":\"다크 모드\",\"browser\":\"Chrome\"")).isEqualTo(204);

		mvc.perform(internal(get(BASE)))
			.andExpect(jsonPath("$.totalItems").value(3))
			.andExpect(jsonPath("$.items[0].kind").value("SUGGESTION"))
			// 건의에는 브라우저 정보가 필요 없다.
			.andExpect(jsonPath("$.items[0].browser").doesNotExist())
			.andExpect(jsonPath("$.items[1].message").value("검색이 안 돼요"))
			.andExpect(jsonPath("$.items[1].browser").value("Chrome"))
			.andExpect(jsonPath("$.items[2].productTitle").value("고토 히토리 1/7"));

		long id = feedback.findAll().getFirst().getId();
		mvc.perform(internal(put(BASE + "/" + id)).content("{\"done\":true}")).andExpect(status().isNoContent());
		mvc.perform(internal(get(BASE))).andExpect(jsonPath("$.totalItems").value(2));
		mvc.perform(internal(get(BASE)).param("done", "true")).andExpect(jsonPath("$.totalItems").value(1));
		mvc.perform(internal(delete(BASE + "/" + id))).andExpect(status().isNoContent());
		mvc.perform(internal(get(BASE)).param("done", "true")).andExpect(jsonPath("$.totalItems").value(0));
	}

	@Test
	void rejectsIncompleteOnes() throws Exception {
		assertThat(submit("\"kind\":\"BUG\",\"message\":\"  \"")).isEqualTo(400);
		assertThat(submit("\"kind\":\"PRODUCT\",\"productId\":" + productId)).isEqualTo(400);
		assertThat(submit("\"kind\":\"PRODUCT\",\"reason\":\"OTHER\",\"productId\":" + productId)).isEqualTo(400);
		assertThat(submit("\"kind\":\"PRODUCT\",\"reason\":\"PRICE\",\"productId\":999999")).isEqualTo(404);
		assertThat(feedback.count()).isZero();
	}

	@Test
	void keepsOneOfIdenticalReports() throws Exception {
		String report = "\"kind\":\"PRODUCT\",\"reason\":\"SOLD_OUT\",\"productId\":" + productId;
		assertThat(submit(report)).isEqualTo(204);
		assertThat(submit(report)).isEqualTo(204);
		assertThat(submit(report + ",\"message\":\"어제부터 품절\"")).isEqualTo(204);
		assertThat(feedback.count()).isEqualTo(2);
	}

	@Test
	void limitsHowOftenOnePersonCanSend() throws Exception {
		for (int i = 0; i < 5; i++) {
			assertThat(submit("\"kind\":\"SUGGESTION\",\"message\":\"" + i + "\"")).isEqualTo(204);
		}
		assertThat(submit("\"kind\":\"SUGGESTION\",\"message\":\"6\"")).isEqualTo(429);
		client = "someone-else" + clients;
		assertThat(submit("\"kind\":\"SUGGESTION\",\"message\":\"7\"")).isEqualTo(204);
	}

	@Test
	void needsInternalToken() throws Exception {
		mvc.perform(get(BASE)).andExpect(status().isUnauthorized());
		mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isUnauthorized());
	}
}
