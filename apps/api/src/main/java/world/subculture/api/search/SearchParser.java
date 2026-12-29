package world.subculture.api.search;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Component;

import world.subculture.api.catalog.TextKeys;
import world.subculture.api.catalog.Work;
import world.subculture.api.catalog.WorkRepository;
import world.subculture.api.nendoroid.NendoroidRepository;
import world.subculture.api.search.SearchDictionary.Word;
import world.subculture.api.search.SearchQuery.Token;

/** 검색어를 낱말로 나누고 줄임말·비슷한 말·작품명을 풀어낸다. */
@Component
public class SearchParser {

	private static final int MAX_LENGTH = 80;

	private static final int MAX_TOKENS = 6;

	/** 작품은 다른 곳(로컬)에서 바뀌어 들어오기도 하므로 오래 들고 있지 않는다. */
	private static final Duration INDEX_TTL = Duration.ofMinutes(10);

	private final SearchDictionary dictionary;

	private final WorkRepository works;

	private final NendoroidRepository nendoroids;

	private volatile Index index;

	/**
	 * @param workKeys 작품명 키 → 작품 ID
	 * @param nicknames 줄임말 키 → 작품 ID들
	 * @param names 오타를 고칠 때 견줄 이름: 키 → 화면에 보여줄 표기 (작품명, 캐릭터, 줄임말, 상품 낱말)
	 */
	record Index(Instant builtAt, Map<String, Long> workKeys, Map<String, Set<Long>> nicknames,
			Map<String, String> names) {
	}

	public SearchParser(SearchDictionary dictionary, WorkRepository works, NendoroidRepository nendoroids) {
		this.dictionary = dictionary;
		this.works = works;
		this.nendoroids = nendoroids;
	}

	/** @return 찾을 글자가 없으면 null */
	public SearchQuery parse(String q) {
		if (q == null) {
			return null;
		}
		String text = q.length() > MAX_LENGTH ? q.substring(0, MAX_LENGTH) : q;
		String whole = TextKeys.compact(text);
		if (whole.isEmpty()) {
			return null;
		}
		Index index = index();
		List<String> parts = Arrays.stream(text.split("[\\s\\p{Z}]+")).map(TextKeys::compact).filter(s -> !s.isEmpty()).toList();
		List<Token> tokens = new ArrayList<>();
		for (int i = 0; i < parts.size() && tokens.size() < MAX_TOKENS;) {
			// "승리의 여신 니케", "아크릴 스탠드"처럼 여러 낱말이 한 이름이면 붙여서 본다.
			int end = parts.size();
			while (end > i + 1 && !isKnown(String.join("", parts.subList(i, end)), index)) {
				end--;
			}
			String part = String.join("", parts.subList(i, end));
			split(part, index).forEach(p -> tokens.add(token(p, index)));
			i = end;
		}
		return new SearchQuery(whole, worksOf(whole, index), List.copyOf(tokens));
	}

	private boolean isKnown(String text, Index index) {
		String key = TextKeys.normalize(text);
		return dictionary.word(key) != null || dictionary.isCharacter(key) || index.workKeys().containsKey(key) || index.nicknames().containsKey(key);
	}

	/** 띄어 쓰지 않은 "봇치키링"을 작품과 상품 낱말로 나눈다. 양쪽 다 아는 말일 때만 나눈다. */
	private List<String> split(String part, Index index) {
		if (isKnown(part, index)) {
			return List.of(part);
		}
		for (int at = part.length() - 2; at >= 2; at--) {
			String head = part.substring(0, at);
			String tail = part.substring(at);
			boolean workThenWord = isWork(head, index) && dictionary.word(TextKeys.normalize(tail)) != null;
			boolean wordThenWork = isWork(tail, index) && dictionary.word(TextKeys.normalize(head)) != null;
			if (workThenWord || wordThenWork) {
				return List.of(head, tail);
			}
		}
		return List.of(part);
	}

	private static boolean isWork(String text, Index index) {
		String key = TextKeys.normalize(text);
		return index.workKeys().containsKey(key) || index.nicknames().containsKey(key);
	}

	private Token token(String text, Index index) {
		Word word = dictionary.word(TextKeys.normalize(text));
		if (word == null) {
			return new Token(text, List.of(text), worksOf(text, index), Set.of(), false);
		}
		List<String> texts = word.texts().isEmpty() ? List.of(text) : word.texts();
		return new Token(text, texts, worksOf(text, index), word.kinds(), true);
	}

	/** 이름이 같거나, 줄임말이거나, 그 말로 시작하는 작품. "아이"처럼 짧은 말로는 넓히지 않는다. */
	private Set<Long> worksOf(String text, Index index) {
		String key = TextKeys.normalize(text);
		if (dictionary.isCharacter(key)) {
			return Set.of();
		}
		Set<Long> found = new LinkedHashSet<>(index.nicknames().getOrDefault(key, Set.of()));
		if (key.length() >= 2) {
			index.workKeys().forEach((workKey, id) -> {
				if (workKey.equals(key) || (key.length() >= 3 && workKey.startsWith(key))) {
					found.add(id);
				}
			});
		}
		return found;
	}

	Index index() {
		Index current = index;
		if (current == null || current.builtAt().isBefore(Instant.now().minus(INDEX_TTL))) {
			current = build();
			index = current;
		}
		return current;
	}

	/** 테스트나 관리자가 작품을 바꾼 뒤 바로 반영할 때 부른다. */
	public void forgetIndex() {
		index = null;
	}

	private Index build() {
		Map<String, Long> workKeys = new LinkedHashMap<>();
		Map<String, String> names = new LinkedHashMap<>();
		for (Work work : works.findAll()) {
			workKeys.put(work.getNormKey(), work.getId());
			names.put(work.getNormKey(), work.getTitle());
		}
		Map<String, Set<Long>> nicknames = new HashMap<>();
		dictionary.workNicknames().forEach((nickname, titles) -> {
			Set<Long> ids = new LinkedHashSet<>();
			for (String title : titles) {
				workKeys.forEach((key, id) -> {
					if (key.startsWith(title)) {
						ids.add(id);
					}
				});
			}
			if (!ids.isEmpty()) {
				nicknames.put(nickname, ids);
			}
		});
		dictionary.words().forEach((key, word) -> names.putIfAbsent(key, word.label()));
		for (String name : nendoroids.findKoreanNames()) {
			String character = CharacterNames.base(name);
			if (character != null) {
				names.putIfAbsent(TextKeys.normalize(character), character);
			}
		}
		return new Index(Instant.now(), workKeys, nicknames, names);
	}
}
