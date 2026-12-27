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

	private static final Pattern MONTH_ONLY = Pattern.compile("(?<!\\d)(\\d{1,2})\\s*월\\s*(?:\\d\\s*주)?\\s*발매");

	/**
	 * 가챠 전문점은 "[예약/5월발매]"처럼 연도 없이 적는다. 몇 달 안에 나올 상품만 예약을 받으므로 지난달부터 열 달 뒤 사이의
	 * 해로 본다. 예약 상품이 아니면 언제 적은 월인지 알 수 없어 읽지 않는다.
	 */
	public static ReleaseInfo parseGacha(String title, YearMonth now) {
		ReleaseInfo info = parse(title, now);
		Matcher m = MONTH_ONLY.matcher(title);
		if (info.month() != null || !info.preorder() || !m.find()) {
			return info;
		}
		int month = Integer.parseInt(m.group(1));
		if (month < 1 || month > 12) {
			return info;
		}
		YearMonth earliest = now.minusMonths(1);
		YearMonth candidate = YearMonth.of(earliest.getYear(), month);
		return new ReleaseInfo(candidate.isBefore(earliest) ? candidate.plusYears(1) : candidate, true);
	}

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
