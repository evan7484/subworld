package world.subculture.api.nendoroid;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import world.subculture.api.Fixtures;
import world.subculture.api.nendoroid.GoodSmileParser.ListItem;

class GoodSmileParserTest {

	@Test
	void readsOldSiteProduct() {
		OfficialProduct p = GoodSmileParser
			.parseInfoProduct(Fixtures.html("goodsmile-info-product.html", "https://www.goodsmile.info/ja/product/448/"))
			.orElseThrow();

		// 이름 뒤의 읽는 법은 떼고, 사진은 큰 크기로 바꾼다.
		assertThat(p.name()).isEqualTo("ねんどろいど ネコアルク 「換装！謎のジェット飛行」編");
		assertThat(p.series()).isEqualTo("ネコアルク");
		assertThat(p.priceYen()).isEqualTo(3143);
		assertThat(p.releaseMonth()).isEqualTo("2006-04");
		assertThat(p.rerelease()).isEqualTo("【2007年10月再販】");
		assertThat(p.sculptor()).isEqualTo("ねんどろん");
		assertThat(p.imageUrl()).startsWith("https://images.goodsmile.info/").contains("/large/");
		assertThat(p.number()).isNull();
	}

	@Test
	void readsNewSiteProduct() {
		OfficialProduct p = GoodSmileParser
			.parseComProduct(Fixtures.html("goodsmile-com-product.html", "https://www.goodsmile.com/ja/product/34720"))
			.orElseThrow();

		assertThat(p.number()).isEqualTo("2450");
		assertThat(p.name()).isEqualTo("ねんどろいど アトム");
		assertThat(p.series()).isEqualTo("鉄腕アトム");
		assertThat(p.priceYen()).isEqualTo(6100);
		assertThat(p.sculptor()).isEqualTo("LU");
		assertThat(p.imageUrl()).startsWith("https://www.goodsmile.com/gsc-webrevo-sdk-storage-prd/product/image/34720/");
		// 새 사이트는 발매월을 싣지 않는다.
		assertThat(p.releaseMonth()).isNull();
		assertThat(p.rerelease()).isNull();
	}

	@Test
	void readsNewSiteList() {
		var doc = Fixtures.html("goodsmile-com-list.html", "https://www.goodsmile.com/ja/search/list");

		assertThat(GoodSmileParser.parseComList(doc)).startsWith(new ListItem(62188, "2673"), new ListItem(62189, "2669"));
		assertThat(GoodSmileParser.parseComListTotal(doc)).isEqualTo(336);
	}

	@Test
	void pageWithoutProductIsEmpty() {
		var doc = org.jsoup.Jsoup.parse("<html><body>ページが見つかりません</body></html>");

		assertThat(GoodSmileParser.parseInfoProduct(doc)).isEmpty();
		assertThat(GoodSmileParser.parseComProduct(doc)).isEmpty();
	}
}
