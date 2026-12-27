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

	/** "국내서적-코믹스", "일본서적-소설"처럼 앞에 다른 말이 붙는다. */
	private static final Pattern BOOK_LABEL = Pattern.compile("서적|도서|코믹|만화|소설|잡지|화보|라이트노벨");

	/** LP·CD 어느 쪽도 아닌 음반 매체. 음반몰 기본값(LP)으로 잘못 분류되지 않게 먼저 걸러 낸다. */
	private static final Pattern OTHER_MEDIA = Pattern.compile("(?i)cassette|카세트|(?<![a-z])tape(?![a-z])");

	private TypeClassifier() {
	}

	public record Result(ProductType type, String subCategory) {
	}

	/**
	 * @param label 쇼핑몰이 붙인 분류 표기 (예: 애니메이트의 "굿즈-뱃지", "음악"). 없으면 null
	 * @param fallback 표기와 상품명 어디서도 단서를 못 찾았을 때의 종류
	 */
	public static Result classify(String label, String title, ProductType fallback) {
		boolean toyLabel = label == null || label.strip().startsWith("굿즈") || label.strip().startsWith("피규어");
		if (toyLabel && (fallback == ProductType.GACHA || GachaTitle.isGacha(title))) {
			return new Result(ProductType.GACHA, GachaTitle.packing(title));
		}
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
			if (BOOK_LABEL.matcher(l).find()) {
				return new Result(ProductType.BOOK, null);
			}
		}
		return new Result(fromTitle(title, fallback), null);
	}

	private static ProductType fromTitle(String title, ProductType fallback) {
		if (OTHER_MEDIA.matcher(title).find()) {
			return ProductType.ETC;
		}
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
