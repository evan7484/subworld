package world.subculture.api.search;

import java.util.List;
import java.util.Set;

import world.subculture.api.search.SearchDictionary.Kind;

/**
 * 뜻을 풀어 놓은 검색어. 통째로 적힌 것을 찾거나, 모든 낱말이 맞는 것을 찾는다.
 *
 * @param whole 공백 없는 소문자 검색어 전체
 * @param wholeWorks 검색어 전체가 가리키는 작품
 */
public record SearchQuery(String whole, Set<Long> wholeWorks, List<Token> tokens) {

	/**
	 * 낱말 하나. 아래 중 하나라도 맞으면 된다.
	 *
	 * @param text 입력한 그대로 (공백 없는 소문자)
	 * @param texts 이름과 비교할 표기들
	 * @param works 이 낱말이 가리키는 작품
	 * @param kinds 이 낱말이 뜻하는 상품 종류
	 * @param word 작품이나 캐릭터가 아니라 "키링" 같은 상품 낱말인지
	 */
	public record Token(String text, List<String> texts, Set<Long> works, Set<Kind> kinds, boolean word) {
	}
}
