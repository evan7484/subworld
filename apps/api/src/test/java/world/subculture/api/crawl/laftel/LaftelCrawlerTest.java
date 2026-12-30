package world.subculture.api.crawl.laftel;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.Test;

import world.subculture.api.catalog.ProductType;
import world.subculture.api.crawl.CrawledProduct;

class LaftelCrawlerTest {

	private static final String BASE = "https://store.laftel.net";

	@Test
	void readsPreorderFigure() {
		CrawledProduct item = parse("유미아의 아틀리에 - [예약] 유미아 리스펠트 수영복 Ver.",
				"[예약] 유미아 리스펠트 수영복 Ver.. 피규어 &gt; 스케일피규어. 큐즈큐 정품. 2027년 10월 발매. 245,000원, 3월 8일 예약 마감.");

		assertThat(item.workTitle()).isEqualTo("유미아의 아틀리에");
		assertThat(item.title()).isEqualTo("[예약][27년 10월 발매] 유미아 리스펠트 수영복 Ver.");
		assertThat(item.type()).isEqualTo(ProductType.FIGURE);
		assertThat(item.price()).isEqualTo(245000);
		assertThat(item.maker()).isEqualTo("큐즈큐");
		assertThat(item.productUrl()).isEqualTo("https://store.laftel.net/products/77");
	}

	@Test
	void readsGoodsWithoutMakerAndTitleWithDash() {
		CrawledProduct goods = parse("용한소녀 - 용한 부적 트레이딩 포토카드",
				"용한 부적 트레이딩 포토카드. 굿즈 &gt; 트레이딩 굿즈. 정품. 3,500원, 바로 배송.");
		assertThat(goods.type()).isEqualTo(ProductType.GOODS);
		assertThat(goods.subCategory()).isEqualTo("트레이딩 굿즈");
		assertThat(goods.maker()).isNull();

		CrawledProduct dashed = parse("은혼 - [예약] 룩업 미니어처 - 4개입 BOX",
				"[예약] 룩업 미니어처 - 4개입 BOX. 피규어 &gt; 룩업. 메가하우스 정품. 2026년 11월 발매. 32,000원.");
		assertThat(dashed.workTitle()).isEqualTo("은혼");
		assertThat(dashed.title()).isEqualTo("[예약][26년 11월 발매] 룩업 미니어처 - 4개입 BOX");
	}

	@Test
	void readsStockFromStructuredData() {
		String details = "이름. 굿즈 &gt; 트레이딩 굿즈. 정품. 3,500원, 바로 배송.";
		assertThat(parse("작품 - 이름", details).soldOut()).isNull();
		String script = "<script type=\"application/ld+json\">{\"price\":3500,\"availability\":\"%s\"}</script>";
		assertThat(parse("작품 - 이름", details, script.formatted("OutOfStock")).soldOut()).isTrue();
		assertThat(parse("작품 - 이름", details, script.formatted("https://schema.org/InStock")).soldOut()).isFalse();
	}

	@Test
	void ignoresOtherPages() {
		assertThat(LaftelParser.parseProduct(Jsoup.parse("<title>없음</title>", BASE), BASE, "1")).isNull();
	}

	@Test
	void readsNewProductsFirstThenTheStalest() {
		Map<String, Instant> seen = Map.of("1", Instant.ofEpochSecond(300), "2", Instant.ofEpochSecond(100), "3",
				Instant.ofEpochSecond(200));
		LinkedHashSet<String> ids = new LinkedHashSet<>(List.of("5", "4", "3", "2", "1"));

		assertThat(LaftelCrawler.pick(ids, seen, 3)).containsExactly("5", "4", "2");
		assertThat(LaftelCrawler.pick(ids, seen, 0)).containsExactly("5", "4", "2", "3", "1");
	}

	private static CrawledProduct parse(String heading, String description) {
		return parse(heading, description, "");
	}

	private static CrawledProduct parse(String heading, String description, String more) {
		Document page = Jsoup.parse("<meta property=\"og:title\" content=\"" + heading + " | 라프텔 스토어\">"
				+ "<meta property=\"og:description\" content=\"" + description + "\">"
				+ "<meta property=\"og:image\" content=\"https://img/1.jpg\">" + more, BASE);
		return LaftelParser.parseProduct(page, BASE, "77");
	}
}
