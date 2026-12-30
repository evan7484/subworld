package world.subculture.api.crawl.animate;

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

/** 애니메이트 코리아(고도몰) HTML 파서. 네트워크와 분리해 고정 HTML로 테스트한다. */
final class AnimateKoreaParser {

	private static final Pattern BRAND_CD = Pattern.compile("brandCd=(\\d+)");

	private static final Pattern GOODS_NO = Pattern.compile("goodsNo=(\\d+)");

	/** 상품명 앞의 분류 표기: "【굿즈-뱃지】 ..." */
	private static final Pattern LABEL = Pattern.compile("^\\s*【([^】]*)】\\s*");

	private AnimateKoreaParser() {
	}

	/**
	 * 홈 화면 메뉴에서 작품(브랜드) 목록을 읽는다. 하위 브랜드(코드가 3자리를 넘는 것)는
	 * 상위 브랜드 목록에 상품이 이미 포함되므로 뺀다.
	 *
	 * @return brandCd → 작품명 (메뉴 순서 유지)
	 */
	static Map<String, String> parseBrands(Document home) {
		Map<String, String> brands = new LinkedHashMap<>();
		for (Element a : home.select("a[href*=goods_list.php?brandCd=]")) {
			Matcher m = BRAND_CD.matcher(a.attr("href"));
			String name = a.text().strip();
			if (m.find() && m.group(1).length() == 3 && !name.isEmpty()) {
				brands.putIfAbsent(m.group(1), name);
			}
		}
		return brands;
	}

	static List<CrawledProduct> parseList(Document page, String baseUrl, String workTitle,
			ProductType fallbackType) {
		List<CrawledProduct> items = new ArrayList<>();
		for (Element item : page.select("div.item_cont")) {
			Element link = item.selectFirst("a[href*=goodsNo=]");
			Element name = item.selectFirst(".item_name");
			if (link == null || name == null) {
				continue;
			}
			Matcher id = GOODS_NO.matcher(link.attr("href"));
			if (!id.find()) {
				continue;
			}
			String rawTitle = name.text().strip();
			Matcher label = LABEL.matcher(rawTitle);
			String labelText = null;
			String title = rawTitle;
			if (label.find()) {
				labelText = label.group(1);
				title = rawTitle.substring(label.end()).strip();
			}
			if (title.isEmpty()) {
				title = rawTitle;
			}
			TypeClassifier.Result type = TypeClassifier.classify(labelText, title, fallbackType);
			Element img = item.selectFirst(".item_photo_box img");
			items.add(new CrawledProduct(id.group(1), title, type.type(), type.subCategory(),
					parsePrice(item.selectFirst(".item_price")), img != null ? emptyToNull(img.absUrl("src")) : null,
					baseUrl + "/goods/goods_view.php?goodsNo=" + id.group(1), workTitle)
				.withSoldOut(item.selectFirst("img[src*=soldout_icon]") != null));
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

	private static String emptyToNull(String s) {
		return s == null || s.isEmpty() ? null : s;
	}
}
