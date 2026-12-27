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
	void listNumbersAreNormalizedAndOnlyNendoroids() {
		String item = "<a class='p-product-list__link' href='/ja/product/%d'><figcaption class='b-product-item__image__caption'>%s"
				+ "</figcaption><div class='b-product-item__title'><h2>%s</h2></div></a>";
		var doc = org.jsoup.Jsoup.parse(item.formatted(1, "1282‐DX", "ねんどろいど サム")
				+ item.formatted(2, "2587・2586", "ねんどろいど 草壁光＆佐条利人") + item.formatted(3, "600", "figma 初音ミク")
				+ item.formatted(4, "", "ねんどろいどどーる"));

		assertThat(GoodSmileParser.parseComList(doc)).containsExactly(new ListItem(1, "1282-dx"), new ListItem(2, "2587"),
				new ListItem(2, "2586"));
	}

	@Test
	void correctedProductDropsAutomaticValuesOfAnotherCharacter() {
		var n = new Nendoroid("2594", 34669, Nendoroid.Site.COM);
		n.applyOfficial(official("ねんどろいど 御狐神 双熾"), java.time.Instant.EPOCH);
		n.applyGuessedKorean("미케츠카미 소시", "요호×보쿠SS", null);
		n.applyGuessedGender(Nendoroid.Gender.MALE);

		n.correctOfficial(34668, Nendoroid.Site.COM, official("ねんどろいど 白鬼院 凜々蝶"), java.time.Instant.EPOCH);

		assertThat(n.getProductId()).isEqualTo(34668);
		assertThat(n.getNameJa()).isEqualTo("ねんどろいど 白鬼院 凜々蝶");
		assertThat(n.getNameKo()).isNull();
		assertThat(n.getGender()).isNull();

		n.editKorean("시라키인 리리치요", "요호×보쿠SS", null);
		n.correctOfficial(1, Nendoroid.Site.COM, official("ねんどろいど 別人"), java.time.Instant.EPOCH);
		assertThat(n.getNameKo()).isEqualTo("시라키인 리리치요");
	}

	private static OfficialProduct official(String name) {
		return new OfficialProduct(null, name, null, null, null, null, null, null);
	}

	@Test
	void pageWithoutProductIsEmpty() {
		var doc = org.jsoup.Jsoup.parse("<html><body>ページが見つかりません</body></html>");

		assertThat(GoodSmileParser.parseInfoProduct(doc)).isEmpty();
		assertThat(GoodSmileParser.parseComProduct(doc)).isEmpty();
	}
}
