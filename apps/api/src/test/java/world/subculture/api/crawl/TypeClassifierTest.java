package world.subculture.api.crawl;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import world.subculture.api.catalog.ProductType;

class TypeClassifierTest {

	@ParameterizedTest
	@CsvSource(nullValues = "-", value = { "굿즈-뱃지, 캔뱃지 세트, GOODS, 뱃지", "음악, 결속 밴드 앨범, CD, -",
			"음악, 결속 밴드 LP 한정반, LP, -", "Blu-ray, 극장판 1권, BLURAY, -", "포인트경품, 아크릴 스탠드, GOODS, -",
			"-, 화양연화 OST 180g Clear Red Vinyl LP, LP, -", "-, Starboy[2xLP], LP, -",
			"-, 넨도로이드 고토 히토리, FIGURE, -", "-, HELP! 티셔츠, GOODS, -", "-, 오리지널 사운드트랙 CD, CD, -",
			"국내서적-코믹스, 주술회전 1, BOOK, -",
			"-, (당일발송) 반다이(BANDAI) 캡슐토이 주술회전 피규어 (옵션 선택), GACHA, 선택 1개",
			"-, [풀세트/예약/5월발매] 카드캡터 체리 스윙 일본 가챠 풀셋, GACHA, 세트", "-, 세탁 하는 날2 캡슐 가챠 (랜덤단품), GACHA, 랜덤 1개",
			"-, 컬렉션 피규어 RICH 단품 (캡슐), GACHA, -", "-, 브루마의 호이포이 캡슐 No.9 피규어, FIGURE, -",
			"국내서적-코믹스, 가챠 도감 1, BOOK, -", "-, Aimyon - Jealous of Cats (Cassette Tape), ETC, -" })
	void classifies(String label, String title, ProductType expectedType, String expectedSub) {
		TypeClassifier.Result result = TypeClassifier.classify(label, title, ProductType.GOODS);

		assertThat(result.type()).isEqualTo(expectedType);
		assertThat(result.subCategory()).isEqualTo(expectedSub);
	}
}
