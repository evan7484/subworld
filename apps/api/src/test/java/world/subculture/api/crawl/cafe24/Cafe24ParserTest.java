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
	void dropsOtherSpellingsAfterWorkName() {
		assertThat(Cafe24Parser.withoutTrailingParens("스파이 패밀리 (SPY×FAMILY) ()")).isEqualTo("스파이 패밀리");
		assertThat(Cafe24Parser.withoutTrailingParens("기븐(given)")).isEqualTo("기븐");
		assertThat(Cafe24Parser.withoutTrailingParens("5등분의 신부 ()")).isEqualTo("5등분의 신부");
		assertThat(Cafe24Parser.withoutTrailingParens("(이름)")).isEqualTo("(이름)");
	}

	@Test
	void tellsWorkMenuFromMakerMenuOfTheSameShape() {
		Document page = Jsoup.parse("""
				<ul class="menuCategory">
				<li><a href="/product/list.html?cate_no=137">작품별 모아보기 <span>(9)</span></a>
				<ul><li><a href="/product/list.html?cate_no=138">ㄱ,ㄴ</a>
				<ul class="subCategory"><li><a href="/product/list.html?cate_no=184">가면라이더 <span>(4)</span></a></li></ul></li></ul></li>
				<li><a href="/product/list.html?cate_no=143">제조사별 모아보기 <span>(8)</span></a>
				<ul><li><a href="/product/list.html?cate_no=157">ㄱ,ㄴ</a>
				<ul class="subCategory"><li><a href="/product/list.html?cate_no=144">굿스마일 계열 <span>(7)</span></a></li></ul></li></ul></li>
				</ul>""", BASE);
		String menu = "li:has(> a[href=\"/product/list.html?cate_no=%d\"]) ul.subCategory > li > a";

		assertThat(Cafe24Parser.parseWorkCategories(page, menu.formatted(137)))
			.containsExactly(Map.entry("/product/list.html?cate_no=184", "가면라이더"));
		assertThat(Cafe24Parser.parseWorkCategories(page, menu.formatted(143)))
			.containsExactly(Map.entry("/product/list.html?cate_no=144", "굿스마일 계열"));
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
	void readsStockFromTheIconOrTheCartButton() {
		Document page = Jsoup.parse("""
				<ul><li id="anchorBoxId_1"><a class="name">가</a><img src="x.gif" class="icon_img" alt="품절" /></li>
				<li id="anchorBoxId_2"><a class="name">나</a><img src="c.gif" alt="장바구니 담기" class="ec-admin-icon cart" /></li>
				<li id="anchorBoxId_3"><a class="name">다</a><img src="n.gif" class="icon_img" alt="New" /></li>
				<li id="anchorBoxId_4"><a class="name">라</a><div ec-data-price="품절"></div></li></ul>
				""", BASE);

		assertThat(Cafe24Parser.parseList(page, BASE, ProductType.FIGURE, null, null, false))
			.extracting(CrawledProduct::soldOut)
			.containsExactly(true, false, null, true);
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

	@Test
	void readsOldSkinWithoutAnchorIdsAndStripsMenuCounts() {
		Document page = Jsoup.parse("""
				<ul class="subCategory"><li><a href="/product/list.html?cate_no=196">귀멸의칼날 <span>(129)</span></a></li></ul>
				<div class="xans-element- xans-product xans-product-listnormal"><ul>
				<li class="xans-record-">
				  <a href="/product/detail.html?product_no=26944&cate_no=196&display_group=1" class="prdImg"><img src="//www.shop.example/web/product/medium/a.jpg"/></a>
				  <a href="/product/detail.html?product_no=26944&cate_no=196&display_group=1" class="name"><span>[예약판매] 귀멸의칼날 아카자 크레넬 4106</span></a>
				  <ul class="xans-element- xans-product xans-product-listitem">
				    <li class=" xans-record-"><strong class="title "><span>판매가</span><span>:</span></strong> <span>62,400원</span></li>
				    <li class=" xans-record-"><strong class="title "><span>제조사</span><span>:</span></strong> <span>Claynel</span></li>
				  </ul>
				</li></ul></div>
				""", BASE);

		assertThat(Cafe24Parser.parseWorkCategories(page, "ul.subCategory > li > a"))
			.containsExactly(Map.entry("/product/list.html?cate_no=196", "귀멸의칼날"));
		assertThat(Cafe24Parser.parseList(page, BASE, ProductType.FIGURE, "귀멸의칼날", null, false))
			.containsExactly(new CrawledProduct("26944", "[예약판매] 귀멸의칼날 아카자 크레넬 4106", ProductType.FIGURE, null, 62400,
					"https://www.shop.example/web/product/medium/a.jpg", BASE + "/product/detail.html?product_no=26944",
					"귀멸의칼날", false));
	}
}
