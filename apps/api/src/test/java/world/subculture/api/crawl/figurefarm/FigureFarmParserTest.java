package world.subculture.api.crawl.figurefarm;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.jsoup.nodes.Document;
import org.junit.jupiter.api.Test;

import world.subculture.api.Fixtures;
import world.subculture.api.catalog.ProductType;
import world.subculture.api.crawl.CrawledProduct;

class FigureFarmParserTest {

	private static final String BASE = "https://www.figurefarm.net";

	private final Document page = Fixtures.html("figurefarm-list.html", BASE + "/shop/big_section.php");

	@Test
	void readsWorksOfTheIndexPageOnly() {
		assertThat(FigureFarmParser.parseWorks(page)).containsExactly(Map.entry("1580", "ㄱ : 기타상품"),
				Map.entry("1421", "건담 시리즈"), Map.entry("1443", "귀멸의 칼날"));
	}

	@Test
	void readsProducts() {
		assertThat(FigureFarmParser.parseList(page, BASE, "귀멸의 칼날")).containsExactly(
				new CrawledProduct("C3A50D68378727F413B946200044C179", "[27년상반기입고] 귀멸의 칼날 넨도로이드 카마도 탄지로",
						ProductType.FIGURE, null, 117400, "https://toyntech.wisacdn.com/_data/product/item/1/a.jpg",
						BASE + "/shop/detail.php?pno=C3A50D68378727F413B946200044C179", "귀멸의 칼날").withSoldOut(false),
				new CrawledProduct("AB12", "귀멸의 칼날 아크릴 스탠드", ProductType.FIGURE, null, null, null,
						BASE + "/shop/detail.php?pno=AB12", "귀멸의 칼날").withSoldOut(true));
	}
}
