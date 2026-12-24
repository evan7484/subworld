package world.subculture.api.crawl.naver;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;

import world.subculture.api.catalog.ProductType;
import world.subculture.api.crawl.CrawlProperties.NaverSearch;
import world.subculture.api.crawl.CrawledProduct;

class NaverShoppingTest {

	private static final String BODY = """
			{"total":3,"start":1,"display":3,"items":[
			 {"title":"<b>스파오</b> 짱구는 못말려 수면잠옷 &amp; 파자마","link":"https://smartstore.naver.com/main/products/1","image":"https://shopping-phinf.pstatic.net/1.jpg",
			  "lprice":"39900","hprice":"","mallName":"SPAO","productId":"1001","productType":"2","brand":"스파오","maker":"이랜드월드","category1":"패션의류"},
			 {"title":"짱구 잠옷 캐릭터 파자마","link":"https://smartstore.naver.com/main/products/2","image":"","lprice":"15000","mallName":"아무상점","productId":"1002","brand":"","maker":""},
			 {"title":"봇치 더 록! OST [LP]","link":"https://www.yes24.com/Product/Goods/3","image":"3.jpg","lprice":"0","mallName":"YES24","productId":"1003","brand":"","maker":""}
			]}""";

	@Test
	void brandSearchKeepsOnlyThatBrandAndRecordsSeller() {
		NaverSearch apparel = new NaverSearch(ProductType.APPAREL, List.of(), List.of("스파오", "SPAO"), List.of(),
				List.of(), false);

		assertThat(NaverShoppingParser.parse(BODY, apparel))
			.containsExactly(new CrawledProduct("1001", "스파오 짱구는 못말려 수면잠옷 & 파자마", ProductType.APPAREL, "스파오", 39900,
					"https://shopping-phinf.pstatic.net/1.jpg", "https://smartstore.naver.com/main/products/1", null,
					true, "SPAO"));
	}

	@Test
	void mallSearchKeepsOnlyThatMallAndClassifiesByTitle() {
		NaverSearch yes24 = new NaverSearch(ProductType.CD, List.of(), List.of(), List.of("yes24"), List.of(), true);

		assertThat(NaverShoppingParser.parse(BODY, yes24)).containsExactly(new CrawledProduct("1003", "봇치 더 록! OST [LP]",
				ProductType.LP, null, null, "3.jpg", "https://www.yes24.com/Product/Goods/3", null, true, "YES24"));
	}

	@Test
	void apiErrorBodyStopsTheRun() {
		assertThatThrownBy(() -> NaverShoppingParser
			.parse("{\"errorMessage\":\"Authentication failed\",\"errorCode\":\"024\"}", new NaverSearch(
					ProductType.CD, List.of(), List.of(), List.of(), List.of(), true)))
			.hasMessageContaining("024");
	}

	@Test
	void expandsBrandAndWorkPlaceholders() {
		NaverSearch search = new NaverSearch(ProductType.APPAREL, List.of("{brand} 콜라보", "{brand} {work}"),
				List.of("스파오", "탑텐"), List.of(), List.of("원피스"), false);

		assertThat(NaverShoppingCrawler.expandQueries(search, List.of("짱구는 못말려", "원피스"))).containsExactly("스파오 콜라보",
				"탑텐 콜라보", "스파오 짱구는 못말려", "탑텐 짱구는 못말려");
	}
}
