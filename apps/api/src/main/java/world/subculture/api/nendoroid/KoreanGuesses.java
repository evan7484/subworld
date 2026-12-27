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
 * 넨도로이드 번호 → 번역한 한글 이름과 작품명 ({@code nendoroid-korean-guess.tsv}).
 *
 * 국내 쇼핑몰에 상품이 없는 넨도로이드는 한글 이름을 가져올 곳이 없어서, 공식 일본어 이름을 우리가 번역해 채운다.
 * 틀린 표기가 섞여 있고, 쇼핑몰에서 맞춘 이름과 관리자가 적은 이름이 항상 우선한다.
 */
@Component
public class KoreanGuesses {

	/** 번역하지 않은 칸은 null이다. */
	public record Guess(String nameKo, String seriesKo) {
	}

	private static final Guess NONE = new Guess(null, null);

	private final Map<String, Guess> byNumber = new HashMap<>();

	/** @param resource 클래스패스의 파일 이름. 없는 파일이면 번역 없이 동작한다 (테스트에서 쓴다) */
	public KoreanGuesses(@Value("${nendoroid.korean-guesses:nendoroid-korean-guess.tsv}") String resource) {
		ClassPathResource file = new ClassPathResource(resource);
		if (!file.exists()) {
			return;
		}
		try (BufferedReader reader = new BufferedReader(
				new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
			reader.readLine(); // 머리글
			for (String line = reader.readLine(); line != null; line = reader.readLine()) {
				String[] cols = line.split("\t", -1);
				if (cols.length == 3 && !cols[0].isBlank()) {
					byNumber.put(NendoroidIndex.key(cols[0].toLowerCase(Locale.ROOT)),
							new Guess(blankToNull(cols[1]), blankToNull(cols[2])));
				}
			}
		}
		catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	public Guess of(String number) {
		return byNumber.getOrDefault(NendoroidIndex.key(number), NONE);
	}

	private static String blankToNull(String s) {
		return s.isBlank() ? null : s.strip();
	}

}
