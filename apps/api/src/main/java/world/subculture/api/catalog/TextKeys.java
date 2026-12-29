package world.subculture.api.catalog;

import java.text.Normalizer;
import java.util.BitSet;
import java.util.Locale;

/** 사이트마다 표기가 다른 작품명("하이큐 !!", "하이큐!!")을 같은 키로 맞춘다. */
public final class TextKeys {

	private TextKeys() {
	}

	/** NFKC 정규화 후 소문자로 바꾸고 글자·숫자만 남긴다. */
	public static String normalize(String text) {
		if (text == null) {
			return "";
		}
		String nfkc = Normalizer.normalize(text, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
		StringBuilder sb = new StringBuilder(nfkc.length());
		nfkc.codePoints().filter(Character::isLetterOrDigit).forEach(sb::appendCodePoint);
		return sb.toString();
	}

	/**
	 * 검색어를 소문자 LIKE 패턴으로 바꾼다. 띄어쓰기를 무시하고 찾도록 공백을 없앤다. 비교하는 컬럼도
	 * {@code replace(lower(컬럼), ' ', '')}로 맞춰야 한다. 와일드카드 문자가 필요한 검색어는 없어 같이 뺀다.
	 *
	 * @return 찾을 글자가 없으면 null
	 */
	public static String likePattern(String q) {
		String cleaned = q == null ? "" : q.replaceAll("[\\s\\p{Z}%_]", "").toLowerCase(Locale.ROOT);
		return cleaned.isEmpty() ? null : "%" + cleaned + "%";
	}

	/**
	 * key가 text 안에 "단어 단위로" 들어 있는지 본다. 띄어쓰기 차이는 무시하되("스트레이독스" = "스트레이 독스"),
	 * 단어 중간에서 시작하거나 끝나는 일치는 버린다("Megadeth" 속 "gad", "울트라맨이야" 속 "울트라맨").
	 *
	 * @param key {@link #normalize} 결과
	 */
	public static boolean containsWords(String text, String key) {
		return words(text).contains(key);
	}

	/** 같은 text를 여러 key와 비교할 때 정규화를 한 번만 하도록 미리 만들어 두는 형태. */
	public static Words words(String text) {
		String nfkc = Normalizer.normalize(text == null ? "" : text, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
		StringBuilder joined = new StringBuilder(nfkc.length());
		BitSet wordStarts = new BitSet();
		BitSet wordEnds = new BitSet();
		boolean inWord = false;
		for (int i = 0; i < nfkc.length();) {
			int cp = nfkc.codePointAt(i);
			i += Character.charCount(cp);
			if (Character.isLetterOrDigit(cp)) {
				if (!inWord) {
					wordStarts.set(joined.length());
					inWord = true;
				}
				joined.appendCodePoint(cp);
			}
			else if (inWord) {
				wordEnds.set(joined.length());
				inWord = false;
			}
		}
		wordEnds.set(joined.length());
		return new Words(joined.toString(), wordStarts, wordEnds);
	}

	public record Words(String joined, BitSet wordStarts, BitSet wordEnds) {

		public boolean contains(String key) {
			if (key.isEmpty()) {
				return false;
			}
			for (int at = joined.indexOf(key); at >= 0; at = joined.indexOf(key, at + 1)) {
				if (wordStarts.get(at) && wordEnds.get(at + key.length())) {
					return true;
				}
			}
			return false;
		}
	}
}
