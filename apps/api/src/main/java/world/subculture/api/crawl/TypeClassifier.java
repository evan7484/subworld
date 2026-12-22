package world.subculture.api.crawl;

import java.util.regex.Pattern;

import world.subculture.api.catalog.ProductType;

/** 상품명과 쇼핑몰 분류 표기에서 상품 종류를 추정한다. */
public final class TypeClassifier {

	private static final Pattern LP = Pattern.compile("(?i)(?<![a-z])(\\d+\\s?x?\\s?)?lp(?![a-z])|vinyl|바이닐");

	private static final Pattern FIGURE = Pattern
		.compile("(?i)피규어|넨도로이드|figma|피그마|프라모델|팝업\\s?퍼레이드|pop up parade|\\d/\\d+\\s?스케일");

	private static final Pattern BLURAY = Pattern.compile("(?i)blu-?ray|블루레이|(?<![a-z])dvd(?![a-z])");

	private static final Pattern CD = Pattern.compile("(?i)(?<![a-z])cd(?![a-z])|(?<![a-z])ost(?![a-z])|앨범|음반");

	private TypeClassifier() {
	}

	public record Result(ProductType type, String subCategory) {
	}

	/**
	 * @param label 쇼핑몰이 붙인 분류 표기 (예: 애니메이트의 "굿즈-뱃지", "음악"). 없으면 null
	 * @param fallback 표기와 상품명 어디서도 단서를 못 찾았을 때의 종류
	 */
	public static Result classify(String label, String title, ProductType fallback) {
		if (label != null) {
			String l = label.strip();
			if (l.startsWith("굿즈")) {
				int dash = l.indexOf('-');
				String sub = dash >= 0 ? l.substring(dash + 1).strip() : null;
				return new Result(ProductType.GOODS, sub == null || sub.isEmpty() ? null : sub);
			}
			if (l.startsWith("음악") || l.startsWith("음반") || l.equalsIgnoreCase("CD")) {
				return new Result(LP.matcher(title).find() ? ProductType.LP : ProductType.CD, null);
			}
			if (BLURAY.matcher(l).find() || l.startsWith("영상")) {
				return new Result(ProductType.BLURAY, null);
			}
			if (l.startsWith("피규어") || l.startsWith("프라모델")) {
				return new Result(ProductType.FIGURE, null);
			}
			if (l.startsWith("서적") || l.startsWith("도서") || l.startsWith("코믹") || l.startsWith("만화")
					|| l.startsWith("소설") || l.startsWith("잡지") || l.startsWith("화보")) {
				return new Result(ProductType.BOOK, null);
			}
		}
		return new Result(fromTitle(title, fallback), null);
	}

	private static ProductType fromTitle(String title, ProductType fallback) {
		if (LP.matcher(title).find()) {
			return ProductType.LP;
		}
		if (BLURAY.matcher(title).find()) {
			return ProductType.BLURAY;
		}
		if (FIGURE.matcher(title).find()) {
			return ProductType.FIGURE;
		}
		if (CD.matcher(title).find()) {
			return ProductType.CD;
		}
		return fallback;
	}
}
