package world.subculture.api.catalog;

import java.text.Normalizer;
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
}
