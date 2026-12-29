package world.subculture.api.search;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import world.subculture.api.catalog.CatalogProperties;
import world.subculture.api.catalog.TextKeys;

/** 검색에서 알아듣는 줄임말과 비슷한 말. search-works.tsv와 search-words.tsv를 고치면 늘어난다. */
@Component
public class SearchDictionary {

	/** 상품명에 적혀 있지 않아도 종류로 찾을 수 있는 말의 뜻. */
	public enum Kind {

		FIGURE, GOODS, GACHA, CD, LP, BLURAY, BOOK, SCALE, PRIZE, NENDOROID, PREORDER

	}

	/**
	 * @param label 화면에 보여줄 말
	 * @param texts 상품명과 비교할 표기 (공백 없는 소문자)
	 */
	public record Word(String label, List<String> texts, Set<Kind> kinds) {
	}

	/** 작품이 아니라 캐릭터 이름인 것 → 그 작품명의 키. 검색을 작품 전체로 넓히지 않고, 관련 작품으로만 보여준다. */
	private static final Map<String, String> CHARACTERS = Map.of("하츠네미쿠", "보컬로이드", "미쿠", "보컬로이드");

	private final Map<String, Word> words = new LinkedHashMap<>();

	/** 줄임말의 키 → 그 작품명 앞부분의 키들 */
	private final Map<String, Set<String>> workNicknames = new HashMap<>();

	public SearchDictionary(CatalogProperties catalog) {
		for (String[] columns : read("search-words.tsv")) {
			List<String> forms = split(columns[0]);
			Set<Kind> kinds = EnumSet.noneOf(Kind.class);
			if (columns.length > 1) {
				split(columns[1]).forEach(kind -> kinds.add(Kind.valueOf(kind)));
			}
			Word word = new Word(forms.getFirst(),
					shortest(forms.stream().filter(f -> !f.startsWith("~")).map(TextKeys::compact).toList()),
					Collections.unmodifiableSet(kinds));
			forms.forEach(form -> words.put(TextKeys.normalize(form), word));
		}
		for (String[] columns : read("search-works.tsv")) {
			split(columns[1]).forEach(nick -> addNickname(nick, columns[0]));
		}
		for (CatalogProperties.WorkAlias alias : catalog.workAliases()) {
			alias.aliases().forEach(other -> addNickname(other, alias.title()));
		}
	}

	private void addNickname(String nickname, String title) {
		String key = TextKeys.normalize(nickname);
		if (!CHARACTERS.containsKey(key)) {
			workNicknames.computeIfAbsent(key, k -> new LinkedHashSet<>()).add(TextKeys.normalize(title));
		}
	}

	/** 작품이 아니라 캐릭터를 찾는 말인지. */
	boolean isCharacter(String key) {
		return CHARACTERS.containsKey(key);
	}

	/** @return 캐릭터 이름이 아니면 null */
	String workOfCharacter(String key) {
		return CHARACTERS.get(key);
	}

	/** @param key {@link TextKeys#normalize} 결과. 모르는 말이면 null */
	Word word(String key) {
		return words.get(key);
	}

	Map<String, Word> words() {
		return words;
	}

	Map<String, Set<String>> workNicknames() {
		return workNicknames;
	}

	/** 다른 표기를 품은 긴 표기는 비교할 필요가 없다 ("아크릴스탠"이 "아크릴스탠드"를 찾는다). */
	private static List<String> shortest(List<String> texts) {
		return texts.stream()
			.distinct()
			.filter(t -> texts.stream().noneMatch(other -> !other.equals(t) && t.contains(other)))
			.toList();
	}

	private static List<String> split(String list) {
		return Arrays.stream(list.split(",")).map(String::strip).filter(s -> !s.isEmpty()).toList();
	}

	private static List<String[]> read(String file) {
		List<String[]> rows = new ArrayList<>();
		try (BufferedReader reader = new BufferedReader(
				new InputStreamReader(new ClassPathResource(file).getInputStream(), StandardCharsets.UTF_8))) {
			for (String line; (line = reader.readLine()) != null;) {
				if (!line.isBlank() && !line.startsWith("#")) {
					rows.add(line.split("\t"));
				}
			}
		}
		catch (IOException e) {
			throw new UncheckedIOException(file, e);
		}
		return rows;
	}
}
