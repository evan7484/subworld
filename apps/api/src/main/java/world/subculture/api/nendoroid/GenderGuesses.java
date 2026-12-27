package world.subculture.api.nendoroid;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * 번호 → 추정 성별 ({@code nendoroid-gender-guess.csv}).
 *
 * 성별은 공식 페이지에 없다. 이 파일은 캐릭터 이름과 작품명만 보고 추정해 만든 것이라 틀린 값이 섞여 있고,
 * 관리자가 직접 적은 값이 항상 우선한다. 다른 데이터베이스에서 옮겨 온 것이 아니다.
 */
@Component
public class GenderGuesses {

	private final Map<String, Nendoroid.Gender> byNumber;

	/** @param resource 클래스패스의 파일 이름. 없는 파일이면 추정값 없이 동작한다 (테스트에서 쓴다) */
	public GenderGuesses(@Value("${nendoroid.gender-guesses:nendoroid-gender-guess.csv}") String resource) {
		this.byNumber = load(resource);
	}

	public Nendoroid.Gender of(String number) {
		return byNumber.get(NendoroidIndex.key(number));
	}

	private static Map<String, Nendoroid.Gender> load(String resource) {
		Map<String, Nendoroid.Gender> guesses = new HashMap<>();
		ClassPathResource file = new ClassPathResource(resource);
		if (!file.exists()) {
			return guesses;
		}
		try (BufferedReader reader = new BufferedReader(
				new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
			reader.readLine(); // 머리글
			for (String line = reader.readLine(); line != null; line = reader.readLine()) {
				String[] cols = line.strip().split(",");
				if (cols.length == 2 && !cols[0].isBlank()) {
					guesses.put(NendoroidIndex.key(cols[0].toLowerCase(Locale.ROOT)), Nendoroid.Gender.valueOf(cols[1]));
				}
			}
		}
		catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return guesses;
	}

}
