package world.subculture.api.nendoroid;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 국내 쇼핑몰 상품명에서 넨도로이드 번호와 한글 이름을 읽는다.
 *
 * <ul>
 * <li>피규어프레소: "[입고완료][굿스마일컴퍼니] 킬라킬 넨도로이드 No.407 마토이 류코", "넨도로이드 No.167-B 햇볕에 그을린 치르노"</li>
 * <li>매니아하우스: "[예약판매] 넨도로이드 1894 길티기어 램리썰발렌타인 재판" (이름에 작품명이 섞여 있다)</li>
 * </ul>
 *
 * @param number 색인과 같은 표기 ("407", "167b")
 * @param clean true면 이름에 작품명이 섞이지 않은 깔끔한 표기
 */
public record ShopTitle(String number, String nameKo, boolean clean) {

	private static final Pattern WITH_NO = Pattern
		.compile("넨도로이드(?:\\s*베이직)?\\s*No\\.?\\s*(\\d{1,4})(?:-?([A-Za-z]))?(-DX)?(?![\\dA-Za-z])\\s*(.*)$");

	private static final Pattern BARE = Pattern.compile("넨도로이드(?:\\s*베이직)?\\s*(\\d{3,4})\\s+(.+)$");

	/** 이름 뒤에 붙는 판매 조건 표기. */
	private static final Pattern TRAILER = Pattern
		.compile("\\s*(?:[(\\[][^)\\]]*(?:재판|특전|예약|한정|입고)[^)\\]]*[)\\]]|재판)\\s*$");

	public static Optional<ShopTitle> parse(String title) {
		Matcher m = WITH_NO.matcher(title);
		if (m.find()) {
			String suffix = m.group(2) == null ? "" : m.group(2).toLowerCase(Locale.ROOT);
			// "No.1118-DX"는 기본판과 다른 상품이라 번호도 따로다 ("1118-dx").
			return of(m.group(1) + suffix, m.group(3) != null, m.group(4), true);
		}
		m = BARE.matcher(title);
		if (m.find()) {
			return of(m.group(1), false, m.group(2), false);
		}
		return Optional.empty();
	}

	private static Optional<ShopTitle> of(String digits, boolean dx, String rest, boolean clean) {
		String name = rest;
		for (String before = null; !name.equals(before);) {
			before = name;
			name = TRAILER.matcher(name).replaceFirst("");
		}
		name = name.strip();
		// 색인은 세 자리 미만 번호를 "001"처럼 0으로 채운다.
		String number = digits.replaceFirst("^(\\d{1,2})(\\D?)$", "0$1$2").replaceFirst("^(\\d{2})(\\D?)$", "0$1$2");
		return name.isEmpty() ? Optional.empty() : Optional.of(new ShopTitle(dx ? number + "-dx" : number, name, clean));
	}
}
