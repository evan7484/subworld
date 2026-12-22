package world.subculture.api.crawl.cafe24;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.Test;

import world.subculture.api.Fixtures;
import world.subculture.api.catalog.ProductType;
import world.subculture.api.crawl.CrawledProduct;

class Cafe24ParserTest {

	private static final String BASE = "https://shop.example";

	@Test
	void readsWorkCategoriesFromSelector() {
		Map<String, String> categories = Cafe24Parser.parseWorkCategories(Fixtures.html("cafe24-list.html", BASE),
				"a[data-key][href*=cate_no=]");

		assertThat(categories).containsExactly(Map.entry("/product/list.html?cate_no=1002", "문호 스트레이 독스"),
				Map.entry("/product/list.html?cate_no=1186", "기타"));
	}

	@Test
	void readsProductsAcrossSkinVariants() {
		List<CrawledProduct> items = Cafe24Parser.parseList(Fixtures.html("cafe24-list.html", BASE), BASE,
				ProductType.ETC, null, null, false);

		assertThat(items).containsExactly(
				new CrawledProduct("80968", "[예약상품/26년 1월] 넨도로이드 나카지마 아츠시", ProductType.FIGURE, null, 120300,
						"https://cafe24.poxo.com/ec01/shop/a.jpg", BASE + "/product/detail.html?product_no=80968",
						null),
				new CrawledProduct("7791", "The Weeknd - Starboy[2xLP, Red Marbled]", ProductType.LP, null, 68500,
						"https://shop.example/web/product/medium/b.png",
						BASE + "/product/detail.html?product_no=7791", null));
	}

	@Test
	void takesWorkTitleFromBracketedPrefix() {
		Pattern pattern = Pattern.compile("^\\[[^\\]]*\\]\\s*\\[[^\\]]*\\]\\s*\\[([^\\]]+)\\]\\s*");
		Document page = Jsoup.parse("""
				<ul><li id="anchorBoxId_1"><a class="name">[입고완료][세가][에반게리온 신극장판] FIGURIZMα 아스카</a></li>
				<li id="anchorBoxId_2"><a class="name">[예약상품/27년 7월][로켓보이] 오리지널 바니 1/6</a></li></ul>
				""", BASE);

		List<CrawledProduct> items = Cafe24Parser.parseList(page, BASE, ProductType.FIGURE, null, pattern, false);

		assertThat(items).extracting(CrawledProduct::workTitle, CrawledProduct::title)
			.containsExactly(tuple("에반게리온 신극장판", "FIGURIZMα 아스카"), tuple(null, "[예약상품/27년 7월][로켓보이] 오리지널 바니 1/6"));
	}
}
