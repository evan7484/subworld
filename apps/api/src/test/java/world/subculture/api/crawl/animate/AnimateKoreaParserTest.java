package world.subculture.api.crawl.animate;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import world.subculture.api.Fixtures;
import world.subculture.api.catalog.ProductType;
import world.subculture.api.crawl.CrawledProduct;

class AnimateKoreaParserTest {

	private static final String BASE = "https://www.animate-onlineshop.co.kr";

	@Test
	void readsTopLevelBrandsOnceInMenuOrder() {
		Map<String, String> brands = AnimateKoreaParser.parseBrands(Fixtures.html("animate-home.html", BASE + "/"));

		assertThat(brands).containsExactly(Map.entry("004", "THE IDOLM@STER"), Map.entry("120", "봇치 더 록!"),
				Map.entry("060", "논캐릭"));
	}

	@Test
	void readsProductsAndSplitsLabelFromTitle() {
		List<CrawledProduct> items = AnimateKoreaParser
			.parseList(Fixtures.html("animate-list.html", BASE + "/goods/goods_list.php"), BASE, "봇치 더 록!",
					ProductType.GOODS);

		assertThat(items).hasSize(3);
		assertThat(items.get(0)).isEqualTo(new CrawledProduct("1000095870", "봇치 더 록! 리유저블 쇼핑백 / 봇치",
				ProductType.GOODS, "가방", 18000, "http://animate.godohosting.com/Goods/8809954469244.jpg",
				BASE + "/goods/goods_view.php?goodsNo=1000095870", "봇치 더 록!").withSoldOut(false));
		assertThat(items.get(1).soldOut()).isTrue();
		assertThat(items.get(1).type()).isEqualTo(ProductType.CD);
		assertThat(items.get(1).price()).isNull();
		assertThat(items.get(2).type()).isEqualTo(ProductType.FIGURE);
		assertThat(items.get(2).imageUrl()).isNull();
	}
}
