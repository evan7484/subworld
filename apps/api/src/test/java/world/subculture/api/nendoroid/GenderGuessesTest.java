package world.subculture.api.nendoroid;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class GenderGuessesTest {

	@Test
	void bundledFileParsesAndCoversKnownCharacters() {
		GenderGuesses guesses = new GenderGuesses("nendoroid-gender-guess.csv");
		// 파일의 모든 줄이 MALE/FEMALE/OTHER여야 읽힌다 (아니면 생성자가 예외를 던진다).
		assertThat(guesses.of("2996")).isNotNull();
		assertThat(guesses.of("없는번호")).isNull();
	}

	@Test
	void missingFileMeansNoGuesses() {
		assertThat(new GenderGuesses("no-gender-guesses.csv").of("2996")).isNull();
	}

}
