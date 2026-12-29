package world.subculture.api.web;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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

import world.subculture.api.catalog.CatalogIngestService;
import world.subculture.api.catalog.ProductRepository;
import world.subculture.api.catalog.ProductType;
import world.subculture.api.catalog.WorkRepository;
import world.subculture.api.crawl.CrawledProduct;
import world.subculture.api.nendoroid.Nendoroid;
import world.subculture.api.nendoroid.NendoroidLinker;
import world.subculture.api.nendoroid.NendoroidRepository;
import world.subculture.api.nendoroid.OfficialProduct;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NendoroidApiTest {

	@Autowired
	MockMvc mvc;

	@Autowired
	NendoroidRepository nendoroids;

	@Autowired
	NendoroidLinker linker;

	@Autowired
	CatalogIngestService ingest;

	@Autowired
	ProductRepository products;

	@Autowired
	WorkRepository works;

	@Autowired
	world.subculture.api.DbCleaner db;

	@BeforeEach
	void seed() {
		db.clear();
		save("407", "ねんどろいど 纏流子", "キルラキル", 4000);
		save("1560", "ねんどろいど デンジ", "チェンソーマン", 5500);
		save("001", "ねんどろいど ネコアルク", "ネコアルク", 3143);
		ingest.ingest("figurepresso", new CrawledProduct("a", "킬라킬 넨도로이드 No.407 마토이 류코", ProductType.FIGURE, null,
				62000, null, "https://fp/a", "킬라킬"));
		ingest.ingest("maniahouse", new CrawledProduct("b", "[예약판매] 넨도로이드 407 킬라킬 마토이류코 재판",
				ProductType.FIGURE, null, 58000, null, "https://mh/b", "킬라킬"));
		ingest.finishCrawl();
		linker.relink();
	}

	private void save(String number, String name, String series, int price) {
		Nendoroid n = new Nendoroid(number, 1, Nendoroid.Site.INFO);
		n.applyOfficial(new OfficialProduct(null, name, series, price, "2014-05", null, null, "https://img/" + number),
				Instant.now());
		nendoroids.save(n);
	}

	@Test
	void listsNewestFirstWithKoreanNameFromShopTitles() throws Exception {
		mvc.perform(get("/api/nendoroids"))
			.andExpect(jsonPath("$.totalItems").value(3))
			.andExpect(jsonPath("$.items[0].number").value("1560"))
			// 맞는 쇼핑몰 상품이 없으면 일본어 이름이 그대로 나온다.
			.andExpect(jsonPath("$.items[0].name").value("ねんどろいど デンジ"))
			.andExpect(jsonPath("$.items[1].name").value("마토이 류코"))
			.andExpect(jsonPath("$.items[1].series").value("킬라킬"))
			.andExpect(jsonPath("$.items[1].work.title").value("킬라킬"));
		mvc.perform(get("/api/nendoroids/batch").param("numbers", "1560,99999,001"))
			.andExpect(jsonPath("$.length()").value(2))
			.andExpect(jsonPath("$[0].number").value("1560"))
			.andExpect(jsonPath("$[1].number").value("001"));
		mvc.perform(get("/api/nendoroids").param("q", "류코")).andExpect(jsonPath("$.totalItems").value(1));
		mvc.perform(get("/api/nendoroids").param("q", "デンジ")).andExpect(jsonPath("$.totalItems").value(1));
		mvc.perform(get("/api/nendoroids").param("missingKo", "true").param("sort", "number_asc"))
			.andExpect(jsonPath("$.totalItems").value(2))
			.andExpect(jsonPath("$.items[0].number").value("001"));
	}

	@Test
	void seriesEndpointCountsEveryNendoroidOnce() throws Exception {
		mvc.perform(get("/api/nendoroids/series"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[*].total", org.hamcrest.Matchers.everyItem(org.hamcrest.Matchers.greaterThan(0))))
			.andExpect(jsonPath("$[*].series").isNotEmpty());
	}

	@Test
	void detailListsShopOffersCheapestFirst() throws Exception {
		mvc.perform(get("/api/nendoroids/407"))
			.andExpect(jsonPath("$.nendoroid.priceYen").value(4000))
			.andExpect(jsonPath("$.officialUrl").value("https://www.goodsmile.info/ja/product/1/"))
			.andExpect(jsonPath("$.offers", hasSize(2)))
			.andExpect(jsonPath("$.offers[0].price").value(58000))
			.andExpect(jsonPath("$.offers[0].source.name").value("매니아하우스"))
			.andExpect(jsonPath("$.offers[0].preorder").value(true));
		mvc.perform(get("/api/nendoroids/9999")).andExpect(status().isNotFound());
	}

	@Test
	void manualKoreanNameSurvivesRelinking() throws Exception {
		mvc.perform(patch("/api/admin/nendoroids/407").contentType(MediaType.APPLICATION_JSON)
			.content("{\"nameKo\":\"마토이 류코 (직접 수정)\"}")).andExpect(status().isUnauthorized());
		mvc.perform(patch("/api/admin/nendoroids/407").header("X-Admin-Token", "test-token")
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"nameKo\":\"마토이 류코 (직접 수정)\",\"seriesKo\":\"킬라킬\"}"))
			.andExpect(jsonPath("$.koManual").value(true));

		mvc.perform(post("/api/admin/nendoroids/relink").header("X-Admin-Token", "test-token"))
			.andExpect(jsonPath("$.changed").value(0));
		mvc.perform(get("/api/nendoroids/407"))
			.andExpect(jsonPath("$.nendoroid.name").value("마토이 류코 (직접 수정)"));
	}

	@Test
	void translatedNamesFillGapsAndGiveWayToShopAndAdmin() throws Exception {
		// test-korean-guesses.tsv: 900번은 이름과 작품명, 407번은 쇼핑몰 이름이 이미 있는 경우.
		mvc.perform(get("/api/nendoroids/407")).andExpect(jsonPath("$.nendoroid.name").value("마토이 류코"));
		save("900", "ねんどろいど 満艦飾マコ", "キルラキル", 4000);
		save("901", "ねんどろいど テスト", "テスト作品", 4000);
		linker.relink();
		mvc.perform(get("/api/nendoroids").param("guessedKo", "true"))
			.andExpect(jsonPath("$.totalItems").value(2))
			.andExpect(jsonPath("$.items[1].name").value("만칸쇼쿠 마코"))
			.andExpect(jsonPath("$.items[1].work.title").value("킬라킬"))
			.andExpect(jsonPath("$.items[1].koGuessed").value(true));

		// 쇼핑몰 상품이 나오면 그 이름으로 바뀌고 검토 목록에서 빠진다.
		ingest.ingest("figurepresso", new CrawledProduct("c", "킬라킬 넨도로이드 No.900 만칸쇼쿠 마코 재판판", ProductType.FIGURE,
				null, 62000, null, "https://fp/c", "킬라킬"));
		linker.relink();
		mvc.perform(get("/api/nendoroids/900"))
			.andExpect(jsonPath("$.nendoroid.name").value("만칸쇼쿠 마코 재판판"))
			.andExpect(jsonPath("$.nendoroid.koGuessed").value(false));
		org.assertj.core.api.Assertions.assertThat(linker.relink()).isZero();

		// 관리자가 저장하면 확인한 것이 되고, 작품명이 같은 작품에 연결된다.
		mvc.perform(patch("/api/admin/nendoroids/901").header("X-Admin-Token", "test-token")
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"nameKo\":\"고친 이름\",\"seriesKo\":\"킬라킬\"}"))
			.andExpect(jsonPath("$.nendoroid.koGuessed").value(false))
			.andExpect(jsonPath("$.nendoroid.work.title").value("킬라킬"));
		linker.relink();
		mvc.perform(get("/api/nendoroids/901")).andExpect(jsonPath("$.nendoroid.name").value("고친 이름"));
		mvc.perform(get("/api/nendoroids").param("guessedKo", "true")).andExpect(jsonPath("$.totalItems").value(0));
	}

	@Test
	void adminSetsGenderAndTheListFiltersByIt() throws Exception {
		mvc.perform(get("/api/nendoroids/407")).andExpect(jsonPath("$.nendoroid.gender").doesNotExist());
		mvc.perform(put("/api/admin/nendoroids/407/gender").contentType(MediaType.APPLICATION_JSON)
			.content("{\"gender\":\"FEMALE\"}")).andExpect(status().isUnauthorized());
		mvc.perform(put("/api/admin/nendoroids/407/gender").header("X-Admin-Token", "test-token")
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"gender\":\"FEMALE\"}"))
			.andExpect(jsonPath("$.gender").value("FEMALE"))
			.andExpect(jsonPath("$.genderGuessed").value(false));

		long all = nendoroids.count();
		mvc.perform(get("/api/nendoroids").param("gender", "FEMALE"))
			.andExpect(jsonPath("$.totalItems").value(1))
			.andExpect(jsonPath("$.items[0].number").value("407"));
		mvc.perform(get("/api/nendoroids").param("gender", "MALE")).andExpect(jsonPath("$.totalItems").value(0));
		mvc.perform(get("/api/nendoroids").param("missingGender", "true"))
			.andExpect(jsonPath("$.totalItems").value(all - 1));
		mvc.perform(get("/api/nendoroids").param("gender", "bogus")).andExpect(status().isBadRequest());

		// 추정값은 관리자가 정하지 않은 것에만 들어가고, 검토 목록에 나온다.
		Nendoroid other = nendoroids.findAll().stream().filter(n -> !n.getNumber().equals("407")).findFirst().orElseThrow();
		other.applyGuessedGender(Nendoroid.Gender.MALE);
		Nendoroid fixed = nendoroids.findByNumber("407").orElseThrow();
		fixed.applyGuessedGender(Nendoroid.Gender.MALE);
		nendoroids.saveAll(java.util.List.of(other, fixed));
		mvc.perform(get("/api/nendoroids").param("guessedGender", "true"))
			.andExpect(jsonPath("$.totalItems").value(1))
			.andExpect(jsonPath("$.items[0].number").value(other.getNumber()))
			.andExpect(jsonPath("$.items[0].genderGuessed").value(true));
		mvc.perform(get("/api/nendoroids/407")).andExpect(jsonPath("$.nendoroid.gender").value("FEMALE"));

		// 지우기
		mvc.perform(put("/api/admin/nendoroids/407/gender").header("X-Admin-Token", "test-token")
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"gender\":null}")).andExpect(jsonPath("$.gender").doesNotExist());
	}

}
