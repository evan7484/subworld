package world.subculture.api.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.YearMonth;

import org.junit.jupiter.api.Test;

class ReleaseInfoTest {

	private static final YearMonth NOW = YearMonth.of(2026, 12);

	@Test
	void readsMonthFromShopTags() {
		assertThat(ReleaseInfo.parse("[예약상품/27년 1월] 넨도로이드 나카지마", NOW))
			.isEqualTo(new ReleaseInfo(YearMonth.of(2027, 1), true));
		assertThat(ReleaseInfo.parse("[27년 07월 발매] 팝업 퍼레이드 고토 히토리", NOW))
			.isEqualTo(new ReleaseInfo(YearMonth.of(2027, 7), false));
		assertThat(ReleaseInfo.parse("[예약] 2027년 3월 입고 예정 아크릴 스탠드", NOW).month())
			.isEqualTo(YearMonth.of(2027, 3));
	}

	@Test
	void takesTheStartOfARange() {
		assertThat(ReleaseInfo.parse("[예약상품/26년 12월~27년 01월 입고예정] 넨도로이드", NOW).month())
			.isEqualTo(YearMonth.of(2026, 12));
		assertThat(ReleaseInfo.parse("[27년2-3월입고] 스케일 피규어", NOW).month()).isEqualTo(YearMonth.of(2027, 2));
		assertThat(ReleaseInfo.parse("(27년 02월 발매) 클리어 파일", NOW).month()).isEqualTo(YearMonth.of(2027, 2));
	}

	@Test
	void leavesMonthEmptyWhenNotARelease() {
		// 연도 없이 월만 있거나 반기 표기는 월을 정할 수 없다.
		assertThat(ReleaseInfo.parse("[27년상반기입고] 스케일 피규어", NOW)).isEqualTo(new ReleaseInfo(null, false));
		assertThat(ReleaseInfo.parse("[26년4분기발매-27년1분기입고] 피규어", NOW).month()).isNull();
		assertThat(ReleaseInfo.parse("[예약] 넨도로이드 하츠네 미쿠", NOW)).isEqualTo(new ReleaseInfo(null, true));
		// 발매·예약 문맥이 없는 연월, 범위를 벗어난 연도는 읽지 않는다.
		assertThat(ReleaseInfo.parse("2027년 1월 탁상 달력", NOW).month()).isNull();
		assertThat(ReleaseInfo.parse("1998년 7월 발매판 복각 LP", NOW).month()).isNull();
	}

	@Test
	void gachaPreordersHaveNoYear() {
		YearMonth december = YearMonth.of(2026, 12);
		assertThat(ReleaseInfo.parseGacha("[풀세트/예약/5월발매] 마치보케 일본 가챠", december))
			.isEqualTo(new ReleaseInfo(YearMonth.of(2027, 5), true));
		assertThat(ReleaseInfo.parseGacha("[예약/12월4주발매] 메지루시", december).month()).isEqualTo(december);
		assertThat(ReleaseInfo.parseGacha("[예약/11월발매] 메지루시", december).month()).isEqualTo(YearMonth.of(2026, 11));
		assertThat(ReleaseInfo.parseGacha("[예약/12월발매] 메지루시", YearMonth.of(2027, 1)).month()).isEqualTo(december);
		assertThat(ReleaseInfo.parseGacha("[5월발매] 메지루시", december).month()).isNull();
	}
}
