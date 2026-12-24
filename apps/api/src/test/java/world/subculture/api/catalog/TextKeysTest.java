package world.subculture.api.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TextKeysTest {

	@Test
	void sameWorkWrittenDifferentlyGetsSameKey() {
		assertThat(TextKeys.normalize("하이큐 !!")).isEqualTo(TextKeys.normalize("하이큐!!")).isEqualTo("하이큐");
		assertThat(TextKeys.normalize("문호 스트레이독스")).isEqualTo(TextKeys.normalize("문호 스트레이 독스"));
		assertThat(TextKeys.normalize("【최애의 아이】")).isEqualTo("최애의아이");
		assertThat(TextKeys.normalize("ＳＰＹ×ＦＡＭＩＬＹ")).isEqualTo(TextKeys.normalize("SPY×FAMILY"));
	}

	@Test
	void matchesWholeWordsIgnoringSpacing() {
		assertThat(TextKeys.containsWords("문호 스트레이 독스 아크릴 스탠드", "문호스트레이독스")).isTrue();
		assertThat(TextKeys.containsWords("[2LP] 봇치 더 록! OST", "봇치더록")).isTrue();
		assertThat(TextKeys.containsWords("MEGADETH - MEGADETH (일본반)", "gad")).isFalse();
		assertThat(TextKeys.containsWords("UENO NO MORI BRASS", "omori")).isFalse();
		assertThat(TextKeys.containsWords("서태지 2집 - 울트라맨이야", "울트라맨")).isFalse();
		assertThat(TextKeys.containsWords("Hydeout Productions", "hyde")).isFalse();
	}
}
