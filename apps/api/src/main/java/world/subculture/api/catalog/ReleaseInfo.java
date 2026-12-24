package world.subculture.api.catalog;

import java.time.YearMonth;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 상품명에 적힌 발매 시기와 예약 여부. 쇼핑몰은 "[예약상품/26년 1월]", "[27년 07월 발매]"처럼 상품명에 적는다.
 *
 * @param month 발매(입고) 예정 월. 상품명에 연도까지 적혀 있을 때만 채운다. "27년 2-3월", "26년 12월~27년 01월"처럼
 * 기간이면 시작 월이다
 */
public record ReleaseInfo(YearMonth month, boolean preorder) {

	private static final Pattern YEAR_MONTH = Pattern.compile("(?<!\\d)(\\d{4}|\\d{2})\\s*년\\s*(\\d{1,2})\\s*(?:[-~]\\s*\\d{1,2}\\s*)?월");

	private static final Pattern CONTEXT = Pattern.compile("예약|발매|입고|출시");

	public static ReleaseInfo parse(String title, YearMonth now) {
		boolean preorder = title.contains("예약");
		if (!CONTEXT.matcher(title).find()) {
			return new ReleaseInfo(null, preorder);
		}
		Matcher m = YEAR_MONTH.matcher(title);
		while (m.find()) {
			int year = Integer.parseInt(m.group(1));
			int month = Integer.parseInt(m.group(2));
			if (year < 100) {
				year += 2000;
			}
			// 달력·연도 한정판 같은 상품명의 숫자를 발매 시기로 읽지 않도록 범위를 좁힌다.
			if (month >= 1 && month <= 12 && year >= now.getYear() - 1 && year <= now.getYear() + 3) {
				return new ReleaseInfo(YearMonth.of(year, month), preorder);
			}
		}
		return new ReleaseInfo(null, preorder);
	}
}
