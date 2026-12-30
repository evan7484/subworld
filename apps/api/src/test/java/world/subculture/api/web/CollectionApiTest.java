package world.subculture.api.web;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import tools.jackson.databind.ObjectMapper;
import world.subculture.api.collection.AppUserRepository;
import world.subculture.api.collection.NendoroidRecordRepository;
import world.subculture.api.nendoroid.Nendoroid;
import world.subculture.api.nendoroid.NendoroidRepository;
import world.subculture.api.nendoroid.OfficialProduct;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CollectionApiTest {

	@Autowired
	private world.subculture.api.catalog.CatalogIngestService ingest;

	@Autowired
	private world.subculture.api.catalog.ProductRepository products;

	@Autowired
	private world.subculture.api.figure.FigureLinker figureLinker;

	@Autowired
	private world.subculture.api.figure.FigureRepository figures;

	@Autowired
	private world.subculture.api.nendoroid.NendoroidLinker nendoroidLinker;

	@Autowired
	private world.subculture.api.edit.CatalogEditRepository edits;

	@Autowired
	MockMvc mvc;

	@Autowired
	ObjectMapper json;

	@Autowired
	NendoroidRepository nendoroids;

	@Autowired
	NendoroidRecordRepository records;

	@Autowired
	AppUserRepository users;

	long userId;

	@Autowired
	world.subculture.api.DbCleaner db;

	@BeforeEach
	void seed() throws Exception {
		db.clear();
		save("407", "キルラキル");
		save("408", "キルラキル");
		save("1560", "チェンソーマン");
		userId = loginAs("kakao", "111");
	}

	private void save(String number, String series) {
		Nendoroid n = new Nendoroid(number, 1, Nendoroid.Site.INFO);
		n.applyOfficial(new OfficialProduct(null, "ねんどろいど " + number, series, 5000, null, null, null, null),
				Instant.now());
		nendoroids.save(n);
	}

	private MockHttpServletRequestBuilder internal(MockHttpServletRequestBuilder request) {
		return request.header("X-Internal-Token", "test-internal").contentType(MediaType.APPLICATION_JSON);
	}

	private long loginAs(String provider, String providerId) throws Exception {
		String body = mvc
			.perform(internal(post("/api/internal/users"))
				.content("{\"provider\":\"%s\",\"providerId\":\"%s\",\"nickname\":\"덕후\"}".formatted(provider, providerId)))
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsString();
		return json.readTree(body).get("id").asLong();
	}

	@Test
	void rejectsCallsWithoutInternalToken() throws Exception {
		mvc.perform(get("/api/internal/users/" + userId + "/stats")).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/internal/users/" + userId + "/stats").header("X-Internal-Token", "wrong"))
			.andExpect(status().isUnauthorized());
	}

	@Test
	void sameProviderAccountMapsToSameUser() throws Exception {
		org.assertj.core.api.Assertions.assertThat(loginAs("kakao", "111")).isEqualTo(userId);
		org.assertj.core.api.Assertions.assertThat(loginAs("google", "111")).isNotEqualTo(userId);
	}

	@Test
	void figureRecordKeepsItsNameAfterTheShopsStopSellingIt() throws Exception {
		String base = "/api/internal/users/" + userId + "/figure-records";
		ingest.ingest("figurepresso", new world.subculture.api.crawl.CrawledProduct("s1", "고토 히토리 1/7 스케일",
				world.subculture.api.catalog.ProductType.FIGURE, null, 210000, "https://img/s1", "https://fp/s1", null));
		ingest.finishCrawl();
		figureLinker.relink();
		long productId = products.findBySourceAndExternalId("figurepresso", "s1").orElseThrow().getId();
		long figureId = figures.findAll().getFirst().getId();

		// 이름과 사진은 도감에서 가져오고, 요청에 적힌 이름은 쓰지 않는다.
		mvc.perform(internal(put(base + "/" + figureId))
			.content("{\"status\":\"OWNED\",\"quantity\":1,\"pricePaid\":198000,\"title\":\"가짜 이름\"}"))
			.andExpect(jsonPath("$.figureId").value(figureId))
			.andExpect(jsonPath("$.title").value("고토 히토리 1/7 스케일"))
			.andExpect(jsonPath("$.imageUrl").value("https://img/s1"));

		// 쇼핑몰에서 내려가도 피규어와 기록은 남는다.
		products.deleteById(productId);
		figureLinker.relink();
		mvc.perform(get("/api/figures")).andExpect(jsonPath("$.totalItems").value(0));
		mvc.perform(get("/api/figures/" + figureId)).andExpect(jsonPath("$.figure.name").value("고토 히토리 1/7 스케일"));
		mvc.perform(internal(put(base + "/" + figureId)).content("{\"status\":\"WISH\"}"))
			.andExpect(jsonPath("$.status").value("WISH"))
			.andExpect(jsonPath("$.title").value("고토 히토리 1/7 스케일"));
		mvc.perform(internal(get(base))).andExpect(jsonPath("$.totalItems").value(1));

		// 도감에 없는 피규어를 처음 올릴 때는 브라우저가 갖고 있던 이름이 필요하다.
		mvc.perform(internal(put(base + "/999999")).content("{\"status\":\"OWNED\"}")).andExpect(status().isNotFound());
		mvc.perform(internal(put(base + "/999999"))
			.content("{\"status\":\"OWNED\",\"title\":\"단종된 피규어\",\"imageUrl\":\"javascript:alert(1)\"}"))
			.andExpect(jsonPath("$.title").value("단종된 피규어"))
			.andExpect(jsonPath("$.imageUrl").doesNotExist());

		mvc.perform(internal(delete(base + "/" + figureId))).andExpect(status().isNoContent());
		mvc.perform(internal(get(base))).andExpect(jsonPath("$.totalItems").value(1));
	}

	@Test
	void savesUpdatesAndDeletesARecord() throws Exception {
		String base = "/api/internal/users/" + userId + "/records";
		mvc.perform(internal(put(base + "/407")).content(
				"{\"status\":\"OWNED\",\"quantity\":2,\"pricePaid\":62000,\"purchasedOn\":\"2026-12-01\",\"memo\":\"코믹월드에서\"}"))
			.andExpect(jsonPath("$.quantity").value(2))
			.andExpect(jsonPath("$.nendoroid.number").value("407"));
		// 같은 번호에 다시 저장하면 덮어쓴다.
		mvc.perform(internal(put(base + "/407")).content("{\"status\":\"WISH\"}"))
			.andExpect(jsonPath("$.status").value("WISH"))
			.andExpect(jsonPath("$.quantity").value(1));
		mvc.perform(internal(get(base))).andExpect(jsonPath("$.totalItems").value(1));
		mvc.perform(internal(get(base + "/status")).param("numbers", "407,408"))
			.andExpect(jsonPath("$.407").value("WISH"))
			.andExpect(jsonPath("$.408").doesNotExist());

		mvc.perform(internal(put(base + "/407")).content("{\"status\":\"OWNED\",\"quantity\":0}"))
			.andExpect(status().isBadRequest());
		mvc.perform(internal(put(base + "/9999")).content("{\"status\":\"OWNED\"}")).andExpect(status().isNotFound());

		mvc.perform(internal(delete(base + "/407"))).andExpect(status().isNoContent());
		mvc.perform(internal(get(base + "/407"))).andExpect(status().isNotFound());
	}

	@Test
	void deletingAccountRemovesOnlyThatUsersData() throws Exception {
		long other = loginAs("google", "222");
		for (long id : new long[] { userId, other }) {
			mvc.perform(internal(put("/api/internal/users/" + id + "/records/407")).content("{\"status\":\"OWNED\"}"));
			mvc.perform(internal(put("/api/internal/users/" + id + "/figure-records/999999"))
				.content("{\"status\":\"OWNED\",\"title\":\"도감에 없는 피규어\"}")).andExpect(status().isOk());
		}
		mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
			.delete("/api/internal/users/" + userId)).andExpect(status().isUnauthorized());

		mvc.perform(internal(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
			.delete("/api/internal/users/" + userId))).andExpect(status().isNoContent());

		mvc.perform(internal(get("/api/internal/users/" + userId + "/records"))).andExpect(status().isNotFound());
		mvc.perform(internal(get("/api/internal/users/" + userId + "/figure-records")))
			.andExpect(jsonPath("$.totalItems").value(0));
		mvc.perform(internal(get("/api/internal/users/" + other + "/records"))).andExpect(jsonPath("$.totalItems").value(1));
		mvc.perform(internal(get("/api/internal/users/" + other + "/figure-records")))
			.andExpect(jsonPath("$.totalItems").value(1));
	}

	@Test
	void reservationStaysUntilItIsSentAgain() throws Exception {
		String base = "/api/internal/users/" + userId + "/records/407";
		mvc.perform(internal(put(base)).content(
				"{\"status\":\"PREORDER\",\"pricePaid\":62000,\"reservation\":{\"shop\":\" 도키도키굿즈 \",\"releaseMonth\":\"2027-03\",\"releaseByHand\":true,\"deposit\":10000}}"))
			.andExpect(jsonPath("$.reservation.shop").value("도키도키굿즈"))
			.andExpect(jsonPath("$.reservation.releaseByHand").value(true));

		// 예약 칸을 모르는 예전 화면이 저장해도 지워지지 않는다.
		mvc.perform(internal(put(base)).content("{\"status\":\"OWNED\"}")).andExpect(status().isOk());
		mvc.perform(internal(get(base)))
			.andExpect(jsonPath("$.status").value("OWNED"))
			.andExpect(jsonPath("$.reservation.releaseMonth").value("2027-03"))
			.andExpect(jsonPath("$.reservation.deposit").value(10000));

		mvc.perform(internal(put(base)).content("{\"status\":\"PREORDER\",\"reservation\":{\"releaseMonth\":\"2027-13\"}}"))
			.andExpect(status().isBadRequest());
		mvc.perform(internal(put(base)).content("{\"status\":\"PREORDER\",\"reservation\":{}}")).andExpect(status().isOk());
		mvc.perform(internal(get(base))).andExpect(jsonPath("$.reservation.shop").doesNotExist());

		mvc.perform(internal(put("/api/internal/users/" + userId + "/figure-records/999999"))
			.content("{\"status\":\"PREORDER\",\"title\":\"피규어\",\"reservation\":{\"shop\":\"피규어팜\"}}"))
			.andExpect(jsonPath("$.reservation.shop").value("피규어팜"));
	}

	@Test
	void findsTheNextReleaseMonth() throws Exception {
		String next = java.time.YearMonth.now(java.time.ZoneId.of("Asia/Seoul")).plusMonths(2).toString();
		String title = "[%s년 %s월 발매] 넨도로이드 407 피규어 - 마토이 류코".formatted(next.substring(2, 4), next.substring(5));
		ingest.ingest("dokidoki", new world.subculture.api.crawl.CrawledProduct("d1", title,
				world.subculture.api.catalog.ProductType.FIGURE, null, 60000, null, "https://d/1", null));
		ingest.finishCrawl();
		nendoroidLinker.relink();
		String number = products.findBySourceAndExternalId("dokidoki", "d1").orElseThrow().getNendoroidNumber();
		org.assertj.core.api.Assertions.assertThat(number).isEqualTo("407");
		mvc.perform(get("/api/release-months").param("items", "n:407,n:408,f:1,이상한값"))
			.andExpect(jsonPath("$['n:407']").value(next))
			.andExpect(jsonPath("$['n:408']").doesNotExist());

		// 공식 발매 예정 월이 있으면 쇼핑몰보다 앞선다.
		String later = java.time.YearMonth.parse(next).plusMonths(1).toString();
		Nendoroid n = nendoroids.findByNumber("407").orElseThrow();
		n.setUpcomingMonth(later);
		nendoroids.save(n);
		mvc.perform(get("/api/release-months").param("items", "n:407")).andExpect(jsonPath("$['n:407']").value(later));
		mvc.perform(get("/api/releases/nendoroids"))
			.andExpect(jsonPath("$", hasSize(1)))
			.andExpect(jsonPath("$[0].month").value(later))
			.andExpect(jsonPath("$[0].price").value(60000))
			.andExpect(jsonPath("$[0].nendoroid.number").value("407"));
	}

	@Test
	void editsMadeOnThePublicSiteApplyAtOnceAndAreKept() throws Exception {
		long before = edits.count();
		mvc.perform(post("/api/internal/catalog-edits").contentType(MediaType.APPLICATION_JSON)
			.content("{\"kind\":\"NENDOROID_GENDER\",\"target\":\"407\",\"value\":\"FEMALE\"}")).andExpect(status().isUnauthorized());
		mvc.perform(internal(post("/api/internal/catalog-edits"))
			.content("{\"kind\":\"NENDOROID_GENDER\",\"target\":\"407\",\"value\":\"FEMALE\"}")).andExpect(status().isNoContent());
		mvc.perform(internal(post("/api/internal/catalog-edits"))
			.content("{\"kind\":\"NENDOROID_KOREAN\",\"target\":\"407\",\"value\":\"마토이 류코\",\"extra\":\"킬라킬\"}"))
			.andExpect(status().isNoContent());
		mvc.perform(get("/api/nendoroids/407"))
			.andExpect(jsonPath("$.nendoroid.nameKo").value("마토이 류코"))
			.andExpect(jsonPath("$.nendoroid.koGuessed").value(false))
			.andExpect(jsonPath("$.nendoroid.gender").value("FEMALE"))
			.andExpect(jsonPath("$.nendoroid.genderGuessed").value(false));
		for (String wrong : new String[] { "{\"kind\":\"NENDOROID_GENDER\",\"target\":\"407\",\"value\":\"X\"}",
				"{\"kind\":\"NENDOROID_KOREAN\",\"target\":\"407\"}", "{\"kind\":\"WORK_GENRE\",\"target\":\"999999\",\"value\":\"GAME\"}" }) {
			mvc.perform(internal(post("/api/internal/catalog-edits")).content(wrong)).andExpect(status().isBadRequest());
		}
		org.assertj.core.api.Assertions.assertThat(edits.count()).isEqualTo(before + 2);
	}

	@Test
	void adminSeesHowManyUsersThereAre() throws Exception {
		loginAs("google", "222");
		mvc.perform(internal(put("/api/internal/users/" + userId + "/records/407")).content("{\"status\":\"OWNED\"}"));
		mvc.perform(internal(put("/api/internal/users/" + userId + "/figure-records/999999"))
			.content("{\"status\":\"OWNED\",\"title\":\"피규어\"}"));
		mvc.perform(get("/api/internal/admin/users")).andExpect(status().isUnauthorized());
		mvc.perform(internal(get("/api/internal/admin/users")))
			.andExpect(jsonPath("$.total").value(2))
			.andExpect(jsonPath("$.joinedThisWeek").value(2))
			.andExpect(jsonPath("$.activeThisMonth").value(1))
			.andExpect(jsonPath("$.kakao").value(1))
			.andExpect(jsonPath("$.users.items[0].provider").value("google"))
			.andExpect(jsonPath("$.users.items[0].records").value(0))
			.andExpect(jsonPath("$.users.items[1].records").value(2))
			.andExpect(jsonPath("$.users.items[1].providerId").doesNotExist());
	}

	@Test
	void findsNendoroidsByOfficialProduct() throws Exception {
		Nendoroid n = new Nendoroid("3222", 1143259, Nendoroid.Site.COM);
		n.applyOfficial(new OfficialProduct(null, "ねんどろいど 鏡音レン NT", "ピアプロ", 6000, null, null, null, null), Instant.now());
		nendoroids.save(n);
		mvc.perform(get("/api/nendoroids/by-product").param("site", "COM").param("productId", "1143259"))
			.andExpect(jsonPath("$[0].number").value("3222"));
		// 번호가 다르면 이름으로 찾는다.
		mvc.perform(get("/api/nendoroids/by-product").param("site", "COM").param("productId", "5").param("name", "ねんどろいど 407"))
			.andExpect(jsonPath("$[0].number").value("407"));
		mvc.perform(get("/api/nendoroids/by-product").param("site", "COM").param("productId", "5"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(0)));
	}

	@Test
	void recordsAreSeparatePerUser() throws Exception {
		long other = loginAs("google", "222");
		mvc.perform(internal(put("/api/internal/users/" + userId + "/records/407")).content("{\"status\":\"OWNED\"}"));

		mvc.perform(internal(get("/api/internal/users/" + other + "/records"))).andExpect(jsonPath("$.totalItems").value(0));
	}

	@Test
	void statsCountQuantitySpendingAndSeriesProgress() throws Exception {
		String base = "/api/internal/users/" + userId + "/records";
		mvc.perform(internal(put(base + "/407")).content("{\"status\":\"OWNED\",\"quantity\":2,\"pricePaid\":60000}"));
		mvc.perform(internal(put(base + "/1560")).content("{\"status\":\"OWNED\"}"));
		mvc.perform(internal(put(base + "/408")).content("{\"status\":\"PREORDER\",\"pricePaid\":70000}"));

		mvc.perform(internal(get("/api/internal/users/" + userId + "/stats")))
			.andExpect(jsonPath("$.ownedKinds").value(2))
			.andExpect(jsonPath("$.ownedQuantity").value(3))
			.andExpect(jsonPath("$.preorder").value(1))
			.andExpect(jsonPath("$.wish").value(0))
			// 구매가를 적은 보유분만: 60,000 × 2. 예약분은 지출에 넣지 않는다.
			.andExpect(jsonPath("$.totalSpent").value(120000))
			.andExpect(jsonPath("$.catalogSize").value(3))
			.andExpect(jsonPath("$.series", hasSize(2)))
			.andExpect(jsonPath("$.series[?(@.series=='キルラキル')].owned").value(1))
			.andExpect(jsonPath("$.series[?(@.series=='キルラキル')].total").value(2));
	}
}
