package world.subculture.api.crawl.laftel;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import world.subculture.api.catalog.ProductType;
import world.subculture.api.crawl.CrawledProduct;
import world.subculture.api.crawl.TypeClassifier;

/** 라프텔 스토어 상품 페이지의 메타 태그를 읽는다. 화면 마크업은 클래스 이름이 배포마다 바뀐다. */
final class LaftelParser {

	private static final Pattern PRODUCT = Pattern.compile("/products/(\\d+)$");

	private static final String SITE = " | 라프텔 스토어";

	/** 상품명 뒤에 붙는 "피규어 > 스케일피규어. 큐즈큐 정품. 2027년 10월 발매. 245,000원, 3월 8일 예약 마감." */
	private static final Pattern DETAILS = Pattern.compile(
			"^(?<top>[^>.]+?) > (?<sub>[^.]+)\\. (?:(?<maker>.*?) ?정품\\. )?(?:(?<year>20\\d{2})년 (?<month>\\d{1,2})월 발매\\. )?(?<price>[\\d,]+)원");

	private LaftelParser() {
	}

	/** 사이트맵에 실린 다른 사이트맵 중 상품 것. 최근 달이 앞에 온다. */
	static List<String> productSitemaps(Document index) {
		return index.select("loc").eachText().stream().filter(loc -> loc.contains("/sitemap/products-")).toList();
	}

	/** @return 상품 번호 */
	static List<String> productIds(Document sitemap) {
		List<String> ids = new ArrayList<>();
		for (String loc : sitemap.select("loc").eachText()) {
			Matcher m = PRODUCT.matcher(loc);
			if (m.find()) {
				ids.add(m.group(1));
			}
		}
		return ids;
	}

	/** @return 상품 정보를 못 읽으면 null */
	static CrawledProduct parseProduct(Document page, String baseUrl, String id) {
		String heading = meta(page, "og:title");
		String description = meta(page, "og:description");
		if (heading == null || description == null || !heading.endsWith(SITE)) {
			return null;
		}
		heading = heading.substring(0, heading.length() - SITE.length());
		// "작품 - 상품명"인데 상품명에도 " - "가 들어갈 수 있다. 설명은 상품명으로 시작한다.
		for (int at = heading.indexOf(" - "); at >= 0; at = heading.indexOf(" - ", at + 1)) {
			String title = heading.substring(at + 3);
			if (!description.startsWith(title + ". ")) {
				continue;
			}
			Matcher m = DETAILS.matcher(description.substring(title.length() + 2));
			if (!m.find()) {
				return null;
			}
			String top = m.group("top").strip();
			boolean figure = top.equals("피규어") || top.equals("프라모델");
			TypeClassifier.Result type = TypeClassifier.classify(figure ? top : "굿즈-" + m.group("sub").strip(), title,
					ProductType.GOODS);
			String maker = m.group("maker") == null || m.group("maker").isBlank() ? null : m.group("maker").strip();
			return new CrawledProduct(id, withRelease(title, m.group("year"), m.group("month")), type.type(),
					type.subCategory(), Integer.valueOf(m.group("price").replace(",", "")), meta(page, "og:image"),
					baseUrl + "/products/" + id, heading.substring(0, at).strip(), maker, false, soldOut(page));
		}
		return null;
	}

	/** 다른 쇼핑몰처럼 상품명에 발매 월을 적어 둔다. 발매 일정은 상품명에서 읽는다. */
	private static String withRelease(String title, String year, String month) {
		if (year == null) {
			return title;
		}
		String label = "[" + year.substring(2) + "년 " + month + "월 발매]";
		return title.startsWith("[예약]") ? "[예약]" + label + title.substring(4) : label + " " + title;
	}

	private static final Pattern AVAILABILITY = Pattern.compile("\"availability\"\\s*:\\s*\"(?:https?://schema\\.org/)?(\\w+)\"");

	private static Boolean soldOut(Document page) {
		for (Element script : page.select("script[type=application/ld+json]")) {
			Matcher m = AVAILABILITY.matcher(script.data());
			if (m.find()) {
				return Set.of("OutOfStock", "SoldOut", "Discontinued").contains(m.group(1));
			}
		}
		return null;
	}

	private static String meta(Document page, String property) {
		Element element = page.selectFirst("meta[property=" + property + "]");
		return element == null || element.attr("content").isBlank() ? null : element.attr("content").strip();
	}
}
