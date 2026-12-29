package world.subculture.api.search;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

import world.subculture.api.catalog.TextKeys;

/** 넨도로이드 이름에서 캐릭터 이름만 남긴다. */
final class CharacterNames {

	private static final Pattern VERSION = Pattern
		.compile("(?i)\\s*(?:[(\\[:：].*|\\S*\\s*ver\\.?.*|\\bDX\\b.*|\\d+(?:기|주년|th|\\.0).*|&.*|세트.*)$");

	private static final Pattern NOT_NAME = Pattern.compile("\\d|시리즈|세트|파츠");

	private CharacterNames() {
	}

	/** @return 캐릭터 이름으로 보기 어려우면 null */
	static String base(String name) {
		if (name == null) {
			return null;
		}
		String base = VERSION.matcher(name).replaceFirst("").strip();
		return base.length() < 2 || base.length() > 14 || NOT_NAME.matcher(base).find() ? null : base;
	}

	/** 한 작품의 넨도로이드 이름들에서 캐릭터를 뽑아 많이 나온 순으로. "고토 히토리 승인욕구"는 "고토 히토리"로 센다. */
	static List<String> popular(List<String> names, String workTitle) {
		String work = TextKeys.normalize(workTitle);
		List<String> bases = names.stream()
			.map(CharacterNames::base)
			.filter(Objects::nonNull)
			.filter(base -> !TextKeys.normalize(base).startsWith(work))
			.toList();
		List<String> byLength = bases.stream().distinct().sorted(Comparator.comparingInt(String::length)).toList();
		Map<String, Integer> counts = new LinkedHashMap<>();
		for (String base : bases) {
			String shortest = byLength.stream()
				.filter(other -> base.equals(other) || base.startsWith(other + " "))
				.findFirst()
				.orElse(base);
			counts.merge(shortest, 1, Integer::sum);
		}
		return counts.entrySet()
			.stream()
			.sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
			.map(Map.Entry::getKey)
			.toList();
	}
}
