package world.subculture.api.crawl.naver;

import java.util.ArrayList;
import java.util.List;

import org.jsoup.Jsoup;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import world.subculture.api.catalog.TextKeys;
import world.subculture.api.crawl.CrawlProperties.NaverSearch;
import world.subculture.api.crawl.CrawledProduct;
import world.subculture.api.crawl.TypeClassifier;

/** 네이버 검색 API 쇼핑(shop.json) 응답 파서. */
final class NaverShoppingParser {

	private static final JsonMapper JSON = JsonMapper.builder().build();

	private NaverShoppingParser() {
	}

	/**
	 * @param search 판매처·브랜드 조건과 기본 종류. 조건에 안 맞는 상품은 버린다
	 * @throws NaverApiException API가 오류 본문({@code errorCode})을 돌려준 경우
	 */
	static List<CrawledProduct> parse(String body, NaverSearch search) {
		JsonNode root = JSON.readTree(body);
		if (root.has("errorCode")) {
			throw new NaverApiException(root.path("errorCode").asString() + ": " + root.path("errorMessage").asString());
		}
		List<CrawledProduct> items = new ArrayList<>();
		for (JsonNode item : root.path("items")) {
			String productId = item.path("productId").asString("");
			// 검색어 강조용 <b> 태그와 HTML 엔티티가 섞여 온다.
			String title = Jsoup.parse(item.path("title").asString("")).text().strip();
			String link = item.path("link").asString("");
			String mall = item.path("mallName").asString("").strip();
			String brand = item.path("brand").asString("").strip();
			if (productId.isEmpty() || title.isEmpty() || link.isEmpty()) {
				continue;
			}
			if (!search.malls().isEmpty() && !containsAny(mall, search.malls())) {
				continue;
			}
			String matchedBrand = search.brands().isEmpty() ? null
					: firstContained(brand + " " + item.path("maker").asString("") + " " + title, search.brands());
			if (!search.brands().isEmpty() && matchedBrand == null) {
				continue;
			}
			String digits = item.path("lprice").asString("").replaceAll("[^0-9]", "");
			Integer price = digits.isEmpty() || digits.length() > 9 || digits.equals("0") ? null
					: Integer.valueOf(digits);
			String image = item.path("image").asString("");
			items.add(new CrawledProduct(productId, title,
					search.classifyByTitle() ? TypeClassifier.classify(null, title, search.type()).type()
							: search.type(),
					matchedBrand, price, image.isEmpty() ? null : image, link, null, true,
					mall.isEmpty() ? null : mall));
		}
		return items;
	}

	private static boolean containsAny(String text, List<String> needles) {
		return firstContained(text, needles) != null;
	}

	/** 표기 차이(대소문자, 띄어쓰기)를 무시하고 text에 들어 있는 첫 값을 돌려준다. */
	private static String firstContained(String text, List<String> needles) {
		String haystack = TextKeys.normalize(text);
		for (String needle : needles) {
			String key = TextKeys.normalize(needle);
			if (!key.isEmpty() && haystack.contains(key)) {
				return needle;
			}
		}
		return null;
	}

	static class NaverApiException extends RuntimeException {

		NaverApiException(String message) {
			super("네이버 검색 API 오류 " + message);
		}
	}
}
