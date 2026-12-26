package world.subculture.api.catalog;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * 작품명 → 추정 장르 ({@code work-genre-guess.tsv}, 탭으로 구분).
 *
 * 쇼핑몰은 작품의 장르를 알려 주지 않는다. 이 파일은 작품명만 보고 추정해 만든 것이라 틀린 값이 섞여 있고,
 * 관리자가 직접 정한 값이 항상 우선한다.
 */
@Component
public class WorkGenreGuesses {

	private final Map<String, WorkGenre> byKey = new HashMap<>();

	/** @param resource 클래스패스의 파일 이름. 없는 파일이면 추정값 없이 동작한다 (테스트에서 쓴다) */
	public WorkGenreGuesses(@Value("${catalog.genre-guesses:work-genre-guess.tsv}") String resource) {
		ClassPathResource file = new ClassPathResource(resource);
		if (!file.exists()) {
			return;
		}
		try (BufferedReader reader = new BufferedReader(
				new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
			reader.readLine(); // 머리글
			for (String line = reader.readLine(); line != null; line = reader.readLine()) {
				int tab = line.lastIndexOf('\t');
				if (tab > 0) {
					byKey.put(TextKeys.normalize(line.substring(0, tab)), WorkGenre.valueOf(line.substring(tab + 1).strip()));
				}
			}
		}
		catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** @param normKey 작품의 정규화된 이름 ({@link Work#getNormKey()}) */
	public WorkGenre of(String normKey) {
		return byKey.get(normKey);
	}

}
