package world.subculture.api.search;

import java.text.Normalizer;
import java.util.Map;

import org.springframework.stereotype.Component;

import world.subculture.api.catalog.TextKeys;

/** 결과가 없는 검색어를 아는 이름 중 가장 비슷한 것으로 고친다. 한글은 자모로 풀어 견준다. */
@Component
class SpellingFixer {

	private final SearchParser parser;

	SpellingFixer(SearchParser parser) {
		this.parser = parser;
	}

	/** @return 고칠 것이 없으면 null */
	String fix(String q) {
		Map<String, String> names = parser.index().names();
		String whole = closest(q, names);
		if (whole != null) {
			return whole;
		}
		StringBuilder fixed = new StringBuilder();
		boolean changed = false;
		for (String part : q.strip().split("[\\s\\p{Z}]+")) {
			String better = closest(part, names);
			changed |= better != null;
			fixed.append(fixed.isEmpty() ? "" : " ").append(better != null ? better : part);
		}
		return changed ? fixed.toString() : null;
	}

	/** @return 이미 아는 이름이거나 비슷한 이름이 없으면 null */
	private static String closest(String text, Map<String, String> names) {
		String key = TextKeys.normalize(text);
		if (key.length() < 2 || names.containsKey(key)) {
			return null;
		}
		String letters = letters(key);
		int limit = letters.length() < 6 ? 1 : letters.length() < 14 ? 2 : 3;
		String best = null;
		for (Map.Entry<String, String> name : names.entrySet()) {
			// 짧은 이름끼리는 한 글자만 달라도 다른 말이다.
			if (Math.abs(name.getKey().length() - key.length()) > 1 || (key.length() < 3 && name.getKey().length() < 3)) {
				continue;
			}
			int distance = distance(letters, letters(name.getKey()), limit);
			if (distance <= limit) {
				best = name.getValue();
				limit = distance - 1;
				if (limit < 0) {
					break;
				}
			}
		}
		return best;
	}

	private static String letters(String key) {
		return Normalizer.normalize(key, Normalizer.Form.NFD);
	}

	/** 편집 거리. limit을 넘으면 limit + 1을 준다. */
	static int distance(String a, String b, int limit) {
		if (Math.abs(a.length() - b.length()) > limit) {
			return limit + 1;
		}
		int[] previous = new int[b.length() + 1];
		int[] current = new int[b.length() + 1];
		for (int j = 0; j <= b.length(); j++) {
			previous[j] = j;
		}
		for (int i = 1; i <= a.length(); i++) {
			current[0] = i;
			int smallest = i;
			for (int j = 1; j <= b.length(); j++) {
				int replace = previous[j - 1] + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1);
				current[j] = Math.min(replace, Math.min(previous[j], current[j - 1]) + 1);
				smallest = Math.min(smallest, current[j]);
			}
			if (smallest > limit) {
				return limit + 1;
			}
			int[] swap = previous;
			previous = current;
			current = swap;
		}
		return Math.min(previous[b.length()], limit + 1);
	}
}
