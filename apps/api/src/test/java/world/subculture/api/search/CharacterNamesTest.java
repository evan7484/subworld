package world.subculture.api.search;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

class CharacterNamesTest {

	@Test
	void keepsOnlyTheCharacter() {
		assertThat(CharacterNames.base("마오마오 3기 평상복 Ver.")).isEqualTo("마오마오");
		assertThat(CharacterNames.base("디에고 브란도 DX Ver.")).isEqualTo("디에고 브란도");
		assertThat(CharacterNames.base("캐릭터 보컬 시리즈 01")).isNull();
	}

	@Test
	void countsVariantsAsTheSameCharacter() {
		assertThat(CharacterNames.popular(
				List.of("야마다 료", "고토 히토리 승인욕구", "고토 히토리", "고토 히토리 저지 Ver.", "봇치 더 록 세트"), "봇치 더 록!"))
			.containsExactly("고토 히토리", "야마다 료");
	}
}
