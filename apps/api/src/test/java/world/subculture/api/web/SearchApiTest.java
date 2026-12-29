package world.subculture.api.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import java.util.List;

import com.jayway.jsonpath.JsonPath;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import world.subculture.api.DbCleaner;
import world.subculture.api.catalog.CatalogIngestService;
import world.subculture.api.catalog.ProductType;
import world.subculture.api.crawl.CrawledProduct;
import world.subculture.api.figure.FigureLinker;
import world.subculture.api.search.SearchParser;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SearchApiTest {

	@Autowired
	MockMvc mvc;

	@Autowired
	CatalogIngestService ingest;

	@Autowired
	FigureLinker linker;

	@Autowired
	SearchParser parser;

	@Autowired
	DbCleaner db;

	@BeforeEach
	void seed() {
		db.clear();
		add("1", "블루 아카이브 아로나 아크릴 스탠드", ProductType.GOODS, "블루 아카이브");
		add("2", "시로코 키홀더", ProductType.GOODS, "블루 아카이브");
		add("3", "호시노 1/7 스케일 완성품", ProductType.FIGURE, "블루 아카이브");
		add("4", "귀멸의 칼날 네즈코 키링", ProductType.GOODS, "귀멸의 칼날");
		add("5", "고토 히토리 1/7", ProductType.FIGURE, "봇치 더 록!");
		add("6", "토끼 키링", ProductType.GOODS, "산리오");
		ingest.finishCrawl();
		linker.relink();
		parser.forgetIndex();
	}

	private void add(String id, String title, ProductType type, String work) {
		ingest.ingest("shop", new CrawledProduct(id, title, type, null, 10000, null, "https://shop/" + id, work));
	}

	private List<String> titles(String q) throws Exception {
		String body = mvc.perform(get("/api/products").param("q", q).param("sort", "relevance"))
			.andReturn()
			.getResponse()
			.getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
		return JsonPath.read(body, "$.items[*].title");
	}

	@Test
	void understandsNicknamesSynonymsAndWordOrder() throws Exception {
		assertThat(titles("블아 키링")).containsExactly("시로코 키홀더");
		assertThat(titles("키링 블루아카이브")).containsExactly("시로코 키홀더");
		assertThat(titles("블아키링")).containsExactly("시로코 키홀더");
		assertThat(titles("아크스탠 아로나")).containsExactly("블루 아카이브 아로나 아크릴 스탠드");
		assertThat(titles("히토리 고토")).containsExactly("고토 히토리 1/7");
		assertThat(titles("봇치 피규어")).containsExactly("고토 히토리 1/7");
		assertThat(titles("귀칼 피규어")).isEmpty();
	}

	@Test
	void putsTitlesWithTheQueryFirst() throws Exception {
		assertThat(titles("블루 아카이브")).hasSize(3).first().isEqualTo("블루 아카이브 아로나 아크릴 스탠드");
		// "이블아이"는 블아가 아니다.
		add("7", "봉제인형 이블아이", ProductType.GOODS, "오버로드");
		parser.forgetIndex();
		assertThat(titles("블아")).hasSize(4).last().isEqualTo("봉제인형 이블아이");
		assertThat(titles("키링")).hasSize(3).last().isEqualTo("시로코 키홀더");
	}

	@Test
	void ignoresWildcardsAndBlankQueries() throws Exception {
		assertThat(titles("100%_\\")).isEmpty();
		assertThat(titles(" % ")).hasSize(6);
	}

	@Test
	void worksAndFiguresFollowTheSameRules() throws Exception {
		mvc.perform(get("/api/works").param("q", "블아"))
			.andExpect(jsonPath("$.totalItems").value(1))
			.andExpect(jsonPath("$.items[0].title").value("블루 아카이브"));
		mvc.perform(get("/api/figures").param("q", "블아 피규어")).andExpect(jsonPath("$.totalItems").value(1));
		mvc.perform(get("/api/figures").param("q", "블아 네즈코")).andExpect(jsonPath("$.totalItems").value(0));
	}

	@Test
	void fixesTyposOnlyWhenNothingIsFound() throws Exception {
		mvc.perform(get("/api/search/related").param("q", "귀멸의칼랄"))
			.andExpect(jsonPath("$.corrected").value("귀멸의 칼날"))
			.andExpect(jsonPath("$.works[0].title").value("귀멸의 칼날"));
		mvc.perform(get("/api/search/related").param("q", "블루 아카이브"))
			.andExpect(jsonPath("$.corrected").doesNotExist())
			.andExpect(jsonPath("$.works[0].title").value("블루 아카이브"));
		mvc.perform(get("/api/search/related").param("q", "전혀없는말"))
			.andExpect(jsonPath("$.corrected").doesNotExist())
			.andExpect(jsonPath("$.works.length()").value(0));
	}

	@Test
	void findsTheWorkOfACharacter() throws Exception {
		mvc.perform(get("/api/search/related").param("q", "고토 히토리"))
			.andExpect(jsonPath("$.works[0].title").value("봇치 더 록!"));
	}

	@Test
	void listsWorksWithNicknamesForSuggestions() throws Exception {
		mvc.perform(get("/api/search/names"))
			.andExpect(jsonPath("$[0].label").value("블루 아카이브"))
			.andExpect(jsonPath("$[0].products").value(3))
			.andExpect(jsonPath("$[0].work").doesNotExist())
			.andExpect(jsonPath("$[0].nicknames[?(@ == '블아')]").exists());
	}

	@Test
	void sitemapListsWorksButOnlyComparableFigures() throws Exception {
		mvc.perform(get("/api/sitemap"))
			.andExpect(jsonPath("$.works.length()").value(4))
			.andExpect(jsonPath("$.figures.length()").value(0));
		ingest.ingest("other", new CrawledProduct("5", "고토 히토리 1/7", ProductType.FIGURE, null, 9000, null,
				"https://other/5", "봇치 더 록!"));
		linker.relink();
		mvc.perform(get("/api/sitemap")).andExpect(jsonPath("$.figures.length()").value(1));
	}
}
