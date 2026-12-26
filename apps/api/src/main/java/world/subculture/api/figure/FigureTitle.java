package world.subculture.api.figure;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 쇼핑몰 상품명에서 "어떤 피규어인가"만 남긴 것. 쇼핑몰마다 붙이는 꼬리표(입고 상태, 입고 월, 제조사, 작품명,
 * 재판·한정 표시)를 떼어 같은 피규어끼리 견줄 수 있게 한다.
 *
 * @param display 화면에 보여줄 이름. 앞의 대괄호 꼬리표와 예약금 표시만 뗀다
 * @param text 남은 낱말을 붙여 쓴 것. 띄어쓰기가 달라도 같게 나온다. 이 값이 같으면 같은 이름이고, 비슷한
 * 정도도 이 값으로 잰다. 낱말 순서는 지킨다("베지터 VS 손오공"과 "손오공 VS 베지터"는 다른 피규어다)
 * @param marks 버전을 가르는 낱말(숫자가 든 것, 알파벳 한 글자, 로마 숫자). 이게 다르면 다른 피규어로 본다
 * @param deposit 예약금만 받는 상품인지. 가격이 실제 가격의 일부다
 */
public record FigureTitle(String display, String text, Set<String> marks, boolean deposit) {

	private static final Pattern SQUARE = Pattern.compile("[\\[【][^\\]】]*[\\]】]");

	private static final Pattern ROUND = Pattern.compile("\\(([^)]*)\\)");

	/** 괄호 안에 이런 말이 있으면 판매 조건이지 피규어 이름이 아니다. */
	private static final Pattern ROUND_NOISE = Pattern
		.compile("재판|한정|특전|예약금|내수용|수출용|유통|총판|파트너|선택|개입|병행|정발|정식");

	private static final Pattern MONTH = Pattern.compile("\\d{2,4}\\s*년\\s*\\d{1,2}(\\s*-\\s*\\d{1,2})?\\s*월\\s*\\S*");

	/** 제조사 이름. 쇼핑몰에 따라 적기도 빼기도 해서 비교에서 뺀다. 긴 이름이 먼저 와야 한다. */
	private static final Pattern MAKER = Pattern.compile(String.join("|", "굿스마일 컴퍼니", "굿스마일컴퍼니", "굿스마일",
			"g\\.s\\.c", "good smile company", "코토부키야", "kotobukiya", "반프레스토", "banpresto", "반다이남코",
			"반다이 스피리츠", "반다이", "bandai", "메가하우스", "megahouse", "타이토", "taito", "세가", "sega", "후류",
			"furyu", "맥스팩토리", "max factory", "알터", "애니플렉스", "aniplex", "핫토이", "hot toy", "쓰리제로",
			"three zero", "threezero", "타카라토미", "유니온크리에이티브", "프리잉", "freeing", "메디코스", "medicos", "벨파인",
			"bellfine", "크레넬", "아마쿠니", "시스템 서비스", "system service", "오렌지루즈", "orange rouge"));

	/** 한글과 영문으로 섞어 쓰는 제품 라인 이름을 한 표기로 모은다. */
	private static final String[][] ALIASES = { { "pop up parade|팝업 ?퍼레이드", "popupparade" }, { "피그마", "figma" },
			{ "s\\.h\\.figuarts|shfiguarts|sh피규아츠", "shf" }, { "q ?posket|큐포스켓", "qposket" },
			{ "look ?up|룩업", "lookup" } };

	private static final Pattern SCALE = Pattern.compile("1\\s*/\\s*(\\d{1,2})");

	private static final Pattern NOT_WORD = Pattern.compile("[^0-9a-z가-힣\\s]");

	private static final Set<String> NOISE = Set.of("예약", "예약판매", "입고완료", "재판", "재판매", "재입고", "피규어", "스케일",
			"완성품", "특전포함", "특전", "포함", "한정", "정품", "일반판", "병행", "유통한정", "박스데미지", "시리즈", "ver", "버전",
			"사이즈");

	private static final Pattern MARK = Pattern.compile(".*\\d.*|[a-z]|i{2,3}|iv|vi{0,3}");

	/**
	 * 상품명 맨 끝에 쇼핑몰 관리 번호 네 자리를 붙이는 곳이 있다. 다만 연도("매지컬 미라이 2023")는 버전을 가르는
	 * 말이라 남긴다. 번호가 우연히 연도처럼 생기면 못 묶을 뿐이다.
	 */
	private static final Pattern SHOP_CODE = Pattern.compile("(?!19[89]\\d|20[0-3]\\d)\\d{4}");

	private static final Pattern TRAILING_SHOP_CODE = Pattern.compile("\\s+(?!19[89]\\d|20[0-3]\\d)\\d{4}$");

	private static final Pattern LEADING_TAGS = Pattern.compile("^(\\s*[\\[【][^\\]】]*[\\]】])+\\s*");

	private static final Pattern DEPOSIT_TAG = Pattern.compile("\\s*\\(예약금결제\\)");

	private static final Pattern DOLL = Pattern.compile("넨도로이드\\s*돌");

	/** 넨도로이드 돌 상품인지 (본체·의상 세트·부품 포함). */
	public static boolean isNendoroidDoll(String title) {
		return DOLL.matcher(title).find();
	}

	/**
	 * @param workTitle 상품이 속한 작품명. 쇼핑몰에 따라 상품명에 작품명을 넣기도 빼기도 해서 비교에서 뺀다. 모르면 null
	 */
	public static FigureTitle parse(String title, String workTitle) {
		String t = Normalizer.normalize(title, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
		boolean deposit = t.contains("예약금");
		t = SQUARE.matcher(t).replaceAll(" ");
		t = ROUND.matcher(t)
			.replaceAll(m -> ROUND_NOISE.matcher(m.group(1)).find() ? " "
					: Matcher.quoteReplacement(" " + m.group(1) + " "));
		t = MONTH.matcher(t).replaceAll(" ");
		t = MAKER.matcher(t).replaceAll(" ");
		for (String[] alias : ALIASES) {
			t = t.replaceAll(alias[0], alias[1]);
		}
		t = SCALE.matcher(t).replaceAll(" s$1 ");
		t = NOT_WORD.matcher(t).replaceAll(" ");
		if (workTitle != null) {
			String work = NOT_WORD.matcher(Normalizer.normalize(workTitle, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT))
				.replaceAll("")
				.replace(" ", "");
			if (work.length() >= 2) {
				// 작품명은 띄어쓰기가 달라도("귀멸의칼날") 떼어낸다.
				StringBuilder spaced = new StringBuilder();
				for (int i = 0; i < work.length(); i++) {
					spaced.append(i > 0 ? "\\s*" : "").append(Pattern.quote(String.valueOf(work.charAt(i))));
				}
				t = t.replaceAll(spaced.toString(), " ");
			}
		}
		List<String> words = new ArrayList<>(List.of(t.strip().split("\\s+")));
		if (words.size() > 1 && SHOP_CODE.matcher(words.getLast()).matches()) {
			words.removeLast();
		}
		words.removeIf(word -> word.isEmpty() || NOISE.contains(word));
		// 제품 라인을 한글과 영문으로 두 번 적는 곳이 있다("POP UP PARADE 팝업퍼레이드").
		words = new ArrayList<>(new LinkedHashSet<>(words));
		Set<String> marks = new HashSet<>();
		for (String word : words) {
			if (MARK.matcher(word).matches()) {
				marks.add(word);
			}
		}
		String display = DEPOSIT_TAG.matcher(LEADING_TAGS.matcher(title).replaceFirst("")).replaceAll("").strip();
		display = TRAILING_SHOP_CODE.matcher(display).replaceFirst("");
		return new FigureTitle(display.isEmpty() ? title.strip() : display, String.join("", words), Set.copyOf(marks),
				deposit);
	}

}
