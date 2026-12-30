package world.subculture.api.crawl.figurefarm;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import world.subculture.api.catalog.ProductType;
import world.subculture.api.crawl.CrawledProduct;
import world.subculture.api.crawl.TypeClassifier;

/** 피규어팜(WISA 플랫폼) HTML 파서. */
final class FigureFarmParser {

	private static final Pattern CATEGORY_NO = Pattern.compile("cno1=(\\d+)");

	private static final Pattern PRODUCT_NO = Pattern.compile("pno=([0-9A-Fa-f]+)");

	private FigureFarmParser() {
	}

	/**
	 * 초성별 색인 페이지에서 그 초성의 작품 분류를 읽는다.
	 *
	 * @return 분류 번호(cno1) → 작품명
	 */
	static Map<String, String> parseWorks(Document indexPage) {
		Map<String, String> works = new LinkedHashMap<>();
		for (Element a : indexPage.select("#big_section ul.sub_category li a")) {
			Matcher m = CATEGORY_NO.matcher(a.attr("href"));
			String name = a.text().strip();
			if (m.find() && !name.isEmpty()) {
				works.putIfAbsent(m.group(1), name);
			}
		}
		return works;
	}

	static List<CrawledProduct> parseList(Document page, String baseUrl, String workTitle) {
		List<CrawledProduct> items = new ArrayList<>();
		for (Element box : page.select("div.box:has(p.name a[href*=pno=])")) {
			Element link = box.selectFirst("p.name a");
			Matcher id = PRODUCT_NO.matcher(link.attr("href"));
			String title = link.text().strip();
			if (!id.find() || title.isEmpty()) {
				continue;
			}
			Element img = box.selectFirst(".prdimg img");
			String image = img != null ? img.absUrl("src") : "";
			items.add(new CrawledProduct(id.group(1), title,
					TypeClassifier.classify(null, title, ProductType.FIGURE).type(), null,
					parsePrice(box.selectFirst(".price .sell")), image.isEmpty() ? null : image,
					baseUrl + "/shop/detail.php?pno=" + id.group(1), workTitle)
				// "SOLD OUT" 글자는 모든 상품에 들어 있고, 품절이면 칸에 out이 붙어 보인다.
				.withSoldOut(box.hasClass("out")));
		}
		return items;
	}

	private static Integer parsePrice(Element price) {
		if (price == null) {
			return null;
		}
		String digits = price.text().replaceAll("[^0-9]", "");
		if (digits.isEmpty() || digits.length() > 9) {
			return null;
		}
		return Integer.valueOf(digits);
	}
}
