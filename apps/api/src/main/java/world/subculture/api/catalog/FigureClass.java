package world.subculture.api.catalog;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * 피규어의 대분류. 쇼핑몰의 분류 메뉴(스케일·경품·넨도로이드…)와 같은 구분을 상품명에서 읽는다.
 * 상품명만으로는 못 가리는 것이 많아서 그런 피규어는 null(미분류)이다.
 */
public enum FigureClass {

	NENDOROID("넨도로이드"), POP_UP_PARADE("팝업 퍼레이드"), SCALE("스케일"), PRIZE("경품"), MINI("미니·트레이딩"),
	ACTION("액션·로봇");

	private final String label;

	FigureClass(String label) {
		this.label = label;
	}

	public String label() {
		return label;
	}

	private static final Pattern NENDOROID_NAME = Pattern.compile("넨도로이드|ねんどろいど");

	private static final Pattern POP_UP = Pattern.compile("pop up parade|팝업 ?퍼레이드");

	private static final Pattern ACTION_NAME = Pattern.compile("\\bfigma\\b|피그마|액션 ?피규어|figuarts|robot魂|초합금|메탈 ?빌드"
			+ "|프라모델|프레임 ?암즈|메가미 ?디바이스|핫토이|hot toys?|variable action|리볼텍|revoltech|\\bmafex\\b|마펙스"
			+ "|가동 ?피규어|d스타일|슈퍼미니프라|토이라이즈|아마쿠니테크");

	private static final Pattern MINI_NAME = Pattern.compile("look ?up|룩업|미니 ?피규어|트레이딩|캡슐|가챠|마스코트|쵸비루메"
			+ "|페탓토|오히루네코|치비구루미|후치코|\\bbox\\b|박스 ?세트|개입|전 ?\\d+ ?종|데포르메|치비|puchi|푸치|미니 ?메모리"
			+ "|huggy|허기 ?굿스마일|소프비|sofvi");

	private static final Pattern PRIZE_NAME = Pattern.compile("q ?posket|큐포스켓|누들 ?스토퍼|luminasta|루미나스타|\\bspm\\b"
			+ "|프리미엄 ?피규어|제일복권|이치방쿠지|월드 ?콜렉터블|\\bdxf\\b|coreful|코어풀|trio-try-it|트리오 ?트라이잇|bicute"
			+ "|desktop cute|익시드 ?크리에이티브|relax time|릴랙스 ?타임|figurizm|바이브레이션 ?스타즈|그란디스타|그랜디스타|grandista|maximatic|king of artist"
			+ "|masterlise|\\bamp\\+?|xstellar|xrosslink|yumemirize|moflock|\\baerial\\b|tenitol|glitter ?& ?glamours"
			+ "|match makers|츄코렛|\\bvivit\\b|경품");

	private static final Pattern SCALE_NAME = Pattern.compile("1\\s*/\\s*\\d{1,2}(?!\\d)|스케일|artfx|g\\.e\\.m|\\bgem ?시리즈"
			+ "|precious ?gem|\\bggg\\b|b-style|conofig|kdcolle|f:nex");

	/**
	 * @param maker {@link Makers}가 읽은 제조사. 경품 전문 제조사면 경품으로 본다. 모르면 null
	 * @return 분류. 가릴 수 없으면 null
	 */
	public static FigureClass fromTitle(String title, String maker) {
		String text = title.toLowerCase(Locale.ROOT);
		if (NENDOROID_NAME.matcher(text).find()) {
			return NENDOROID;
		}
		if (POP_UP.matcher(text).find()) {
			return POP_UP_PARADE;
		}
		if (ACTION_NAME.matcher(text).find()) {
			return ACTION;
		}
		if (MINI_NAME.matcher(text).find()) {
			return MINI;
		}
		if (PRIZE_NAME.matcher(text).find()) {
			return PRIZE;
		}
		if (SCALE_NAME.matcher(text).find()) {
			return SCALE;
		}
		// 경품 피규어만 만드는 곳은 라인 이름이 없어도 경품이다.
		if ("반프레스토".equals(maker) || "타이토".equals(maker) || "세가".equals(maker) || "후류".equals(maker)
				|| "시스템서비스".equals(maker)) {
			return PRIZE;
		}
		return null;
	}

}
