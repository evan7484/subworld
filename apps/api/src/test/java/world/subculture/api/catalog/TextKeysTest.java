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
}
