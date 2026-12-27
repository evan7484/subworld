package world.subculture.api.nendoroid;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

/** 굿스마일 공식 사이트 두 곳(구 goodsmile.info, 새 goodsmile.com)의 일본어 페이지를 읽는다. 네트워크와 무관하다. */
public final class GoodSmileParser {

	/** 구 사이트가 상품명 뒤에 붙이는 읽는 법: "… (ねこあるく　ねんどろいど …)" */
	private static final Pattern READING = Pattern.compile("\\s*[（(][\\p{IsHiragana}\\p{IsKatakana}ー\\s　・！？!?「」、。.\\-~〜]+[)）]\\s*$");

	private static final Pattern YEAR_MONTH = Pattern.compile("(\\d{4})\\s*[/年]\\s*(\\d{1,2})");

	private static final Pattern LD_NAME = Pattern.compile("\"name\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");

	private static final Pattern LD_IMAGE = Pattern.compile("\"image\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");

	private static final Pattern LD_PRICE = Pattern.compile("\"price\"\\s*:\\s*\"?(\\d+)");

	private static final Pattern RERELEASE = Pattern.compile("const\\s+releaseDate\\s*=\\s*\"([^\"]*)\"");

	private static final Pattern NUMBER = Pattern.compile("\\d{1,4}[a-z]?(?:-[a-z0-9]+)*");

	private GoodSmileParser() {
	}

	/** 구 사이트 상품 페이지. 넨도로이드 번호는 페이지에 없다. */
	public static Optional<OfficialProduct> parseInfoProduct(Document doc) {
		Map<String, String> spec = new HashMap<>();
		for (Element dt : doc.select("div.itemDetail dl dt")) {
			Element dd = dt.nextElementSibling();
			if (dd != null && dd.tagName().equals("dd")) {
				spec.putIfAbsent(dt.text().strip(), dd.text().strip());
			}
		}
		String name = spec.get("商品名");
		if (name == null || name.isBlank()) {
			return Optional.empty();
		}
		String image = doc.select("meta[property=og:image]").attr("content");
		return Optional.of(new OfficialProduct(null, READING.matcher(name).replaceFirst(""), blankToNull(spec.get("作品名")),
				digits(spec.get("価格")), yearMonth(spec.get("発売時期")), blankToNull(spec.get("再販")),
				blankToNull(spec.get("原型制作")),
				// 목록용 중간 크기 대신 큰 사진을 쓴다. 같은 경로에 크기별로 있다.
				image.isBlank() ? null : image.replace("http://", "https://").replace("/medium/", "/large/")));
	}

	/** 새 사이트 상품 페이지. 이름·사진·가격은 구조화 데이터(JSON-LD)에, 번호와 작품은 본문에 있다. */
	public static Optional<OfficialProduct> parseComProduct(Document doc) {
		String ld = doc.select("script[type=application/ld+json]").stream()
			.map(Element::data)
			.filter(data -> data.contains("\"Product\""))
			.findFirst()
			.orElse("");
		String name = first(LD_NAME, ld);
		if (name == null) {
			return Optional.empty();
		}
		Map<String, String> spec = new HashMap<>();
		for (Element row : doc.select("#specification dl.b-outline-table__detail")) {
			spec.putIfAbsent(row.select("dt").text().strip(), row.select("dd").text().strip());
		}
		String image = first(LD_IMAGE, ld);
		String price = first(LD_PRICE, ld);
		String rerelease = first(RERELEASE, doc.select("script").stream().map(Element::data).reduce("", String::concat));
		return Optional.of(new OfficialProduct(blankToNull(doc.select("li.c-label--code").text().strip()),
				unescape(name), blankToNull(spec.get("作品名")), price != null ? Integer.valueOf(price) : null, null,
				blankToNull(rerelease), blankToNull(spec.get("原型制作")),
				image == null ? null : absolute(doc, unescape(image))));
	}

	/**
	 * 새 사이트의 상품 목록 조각.
	 *
	 * @param number 사진 아래에 적힌 번호(소문자). 번호가 없는 상품(부속품 등)과 넨도로이드가 아닌 상품은 목록에서 빠지고,
	 * 번호 두 개가 함께 적힌 세트("2587・2586")는 번호마다 하나씩 나온다
	 */
	public record ListItem(long productId, String number) {
	}

	public static List<ListItem> parseComList(Document doc) {
		List<ListItem> items = new ArrayList<>();
		for (Element link : doc.select("a.p-product-list__link[href]")) {
			Matcher id = Pattern.compile("/product/(\\d+)").matcher(link.attr("href"));
			String title = link.select(".b-product-item__title").text();
			// figma에도 번호가 있어서 이름으로 가린다.
			if (!id.find() || !(title.contains("ねんどろいど") || title.contains("Nendoroid"))) {
				continue;
			}
			String label = Normalizer
				.normalize(link.select("figcaption.b-product-item__image__caption").text(), Normalizer.Form.NFKC)
				.replaceAll("[‐‑–−]", "-")
				.strip()
				.toLowerCase(Locale.ROOT);
			for (String number : label.split("\\s*・\\s*")) {
				if (NUMBER.matcher(number).matches()) {
					items.add(new ListItem(Long.parseLong(id.group(1)), number));
				}
			}
		}
		return items;
	}

	/** @return 목록 조각 끝에 적힌 전체 건수. 없으면 -1 */
	public static int parseComListTotal(Document doc) {
		String total = doc.select("#search_result_total_count").text().strip();
		return total.matches("\\d+") ? Integer.parseInt(total) : -1;
	}

	private static String absolute(Document doc, String path) {
		if (path.startsWith("http")) {
			return path;
		}
		String base = doc.location() == null || doc.location().isBlank() ? "https://www.goodsmile.com" : doc.location();
		return java.net.URI.create(base).resolve(path).toString();
	}

	private static String yearMonth(String text) {
		if (text == null) {
			return null;
		}
		Matcher m = YEAR_MONTH.matcher(text);
		if (!m.find()) {
			return null;
		}
		int month = Integer.parseInt(m.group(2));
		return month >= 1 && month <= 12 ? "%s-%02d".formatted(m.group(1), month) : null;
	}

	private static Integer digits(String text) {
		if (text == null) {
			return null;
		}
		Matcher m = Pattern.compile("([\\d,]+)\\s*円").matcher(text);
		return m.find() ? Integer.valueOf(m.group(1).replace(",", "")) : null;
	}

	private static String first(Pattern pattern, String text) {
		Matcher m = pattern.matcher(text);
		return m.find() ? m.group(1) : null;
	}

	private static String unescape(String json) {
		return org.jsoup.parser.Parser.unescapeEntities(json.replace("\\/", "/").replace("\\\"", "\""), false);
	}

	private static String blankToNull(String text) {
		return text == null || text.isBlank() ? null : text;
	}
}
