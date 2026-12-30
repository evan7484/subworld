package world.subculture.api.crawl.cafe24;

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

/** Cafe24 쇼핑몰 공통 마크업 파서. 스킨마다 세부 구조가 달라 느슨하게 읽는다. */
final class Cafe24Parser {

	private static final Pattern PRODUCT_NO = Pattern.compile("product_no=(\\d+)");

	private static final Pattern WON = Pattern.compile("([0-9][0-9,]*)\\s*원");

	private Cafe24Parser() {
	}

	/**
	 * @return 카테고리 경로 → 작품명
	 */
	static Map<String, String> parseWorkCategories(Document home, String selector) {
		Map<String, String> categories = new LinkedHashMap<>();
		for (Element a : home.select(selector)) {
			// 메뉴에 "귀멸의칼날 (129)"처럼 상품 수가 붙는 스킨이 있다.
			String name = a.text().replaceFirst("\\s*\\(\\d+\\)\\s*$", "").strip();
			String href = a.attr("href");
			if (!name.isEmpty() && href.startsWith("/")) {
				categories.putIfAbsent(href, name);
			}
		}
		return categories;
	}

	/** "블루 록(BLUE LOCK) ()"처럼 뒤에 붙은 다른 표기와 빈 상품 수를 뗀다. 괄호뿐인 이름은 그대로 둔다. */
	static String withoutTrailingParens(String name) {
		String bare = name.replaceFirst("(?:\\s*\\([^()]*\\))+\\s*$", "").strip();
		return bare.isEmpty() ? name : bare;
	}

	/**
	 * @param workTitle 카테고리 전체가 한 작품일 때의 작품명. 없으면 null
	 * @param workTitlePattern 상품명 앞부분에서 작품명을 뽑는 정규식(그룹 1). 없으면 null
	 * @param requireWork 결과 상품에 그대로 실린다 ({@link CrawledProduct#requireWork()})
	 */
	static List<CrawledProduct> parseList(Document page, String baseUrl, ProductType defaultType, String workTitle,
			Pattern workTitlePattern, boolean requireWork) {
		List<CrawledProduct> items = new ArrayList<>();
		for (Element li : productItems(page)) {
			String externalId = externalId(li);
			String title = title(li);
			if (externalId.isEmpty() || title.isEmpty()) {
				continue;
			}
			String work = workTitle;
			String maker = null;
			if (workTitlePattern != null) {
				Matcher m = workTitlePattern.matcher(title);
				if (m.lookingAt() && m.end() < title.length()) {
					if (work == null) {
						work = m.group(1).strip();
					}
					maker = makerTag(title.substring(0, m.end()));
					title = title.substring(m.end()).strip();
				}
			}
			Element img = productImage(li);
			TypeClassifier.Result type = TypeClassifier.classify(null, title, defaultType);
			items.add(new CrawledProduct(externalId, title, type.type(), type.subCategory(), price(li),
					img != null ? imageUrl(img) : null, baseUrl + "/product/detail.html?product_no=" + externalId,
					work, maker, requireWork, soldOut(li)));
		}
		return items;
	}

	private static final Pattern TAG = Pattern.compile("\\[([^\\]]*)\\]");

	/** "[입고완료][제조사][작품명]"에서 작품명 바로 앞 꼬리표를 제조사로 본다. 꼬리표가 셋 미만이면 null. */
	static String makerTag(String prefix) {
		List<String> tags = new ArrayList<>();
		Matcher m = TAG.matcher(prefix);
		while (m.find()) {
			tags.add(m.group(1).strip());
		}
		return tags.size() >= 3 && !tags.get(tags.size() - 2).isEmpty() ? tags.get(tags.size() - 2) : null;
	}

	/** 요즘 스킨은 상품마다 id="anchorBoxId_번호"가 붙는다. 옛 스킨은 표식이 없어 목록 모듈의 직계 항목을 본다. */
	private static List<Element> productItems(Document page) {
		List<Element> marked = page.select("li[id^=anchorBoxId_]");
		return marked.isEmpty() ? page.select(".xans-product-listnormal > ul > li") : marked;
	}

	private static String externalId(Element li) {
		if (li.id().startsWith("anchorBoxId_")) {
			return li.id().substring("anchorBoxId_".length());
		}
		Element link = li.selectFirst("a[href*=product_no=]");
		if (link == null) {
			return "";
		}
		Matcher m = PRODUCT_NO.matcher(link.attr("href"));
		return m.find() ? m.group(1) : "";
	}

	/** 썸네일 영역에는 "좋아요" 같은 아이콘 이미지도 섞여 있어, 상품 이미지 표식이 있는 것을 먼저 고른다. */
	private static Element productImage(Element li) {
		Element img = li.selectFirst("img[id^=eListPrdImage]");
		if (img == null) {
			img = li.selectFirst("img[src*=/web/product/], img[ec-data-src*=/web/product/]");
		}
		return img != null ? img : li.selectFirst(".thumbnail a > img, .prdImg a > img, a.prdImg > img");
	}

	/** 상품명 요소에서 숨김 처리된 "상품명 :" 라벨을 뺀 텍스트. */
	private static String title(Element li) {
		Element name = li.selectFirst("a.name, .name a, .name");
		if (name == null) {
			return "";
		}
		Element copy = name.clone();
		copy.select(".displaynone, .title").remove();
		return copy.text().replaceFirst("^\\s*:\\s*", "").strip();
	}

	/** 카페24는 품절된 상품에 품절 아이콘을 붙이고 장바구니 버튼을 뺀다. 둘 다 없는 스킨이면 알 수 없다. */
	private static Boolean soldOut(Element li) {
		if (li.selectFirst("img.icon_img[alt=품절], [ec-data-price=품절]") != null) {
			return true;
		}
		return li.selectFirst("img.ec-admin-icon.cart") != null ? false : null;
	}

	private static Integer price(Element li) {
		Element withAttr = li.selectFirst("[ec-data-price]");
		String raw = withAttr != null ? withAttr.attr("ec-data-price") : "";
		if (raw.isBlank()) {
			Element spec = li.selectFirst("ul.xans-product-listitem, ul.spec");
			Matcher m = WON.matcher(spec != null ? spec.text() : li.text());
			raw = m.find() ? m.group(1) : "";
		}
		String digits = raw.replaceAll("[^0-9]", "");
		if (digits.isEmpty() || digits.length() > 9) {
			return null;
		}
		return Integer.valueOf(digits);
	}

	private static String imageUrl(Element img) {
		String src = img.hasAttr("ec-data-src") ? img.attr("ec-data-src") : img.attr("src");
		if (src.isBlank() || src.startsWith("data:")) {
			return null;
		}
		return src.startsWith("//") ? "https:" + src : img.absUrl(img.hasAttr("ec-data-src") ? "ec-data-src" : "src");
	}
}
