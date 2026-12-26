package world.subculture.api.catalog;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * 상품명에서 제조사를 읽는다. 쇼핑몰마다 제조사를 적는 방식이 달라서(대괄호 꼬리표, "타이토 (TAITO)", 문장 중간)
 * 아는 제조사 이름을 찾고, 이름이 없으면 제품 라인("POP UP PARADE"는 굿스마일컴퍼니)으로 짐작한다.
 * 굿즈·음반처럼 제조사를 적지 않는 상품은 null이다.
 */
public final class Makers {

	private record Rule(String maker, Pattern pattern) {
	}

	/** 제조사 이름 그대로 적힌 경우. 앞의 것이 먼저 맞는다(반다이남코가 반다이보다 먼저). */
	private static final List<Rule> NAMES = new ArrayList<>();

	/** 제조사 이름은 없고 제품 라인만 적힌 경우. */
	private static final List<Rule> LINES = new ArrayList<>();

	private static void name(String maker, String... aliases) {
		NAMES.add(new Rule(maker, Pattern.compile(String.join("|", aliases))));
	}

	private static void line(String maker, String... lines) {
		LINES.add(new Rule(maker, Pattern.compile(String.join("|", lines))));
	}

	static {
		name("굿스마일아츠상하이", "굿스마일 ?아츠 ?상하이", "good smile arts shanghai");
		name("굿스마일컴퍼니", "굿스마일 ?컴퍼니", "굿스마일", "g\\.s\\.c", "good smile company");
		name("맥스팩토리", "맥스 ?팩토리", "max factory");
		name("오렌지루즈", "오렌지 ?루즈", "orange rouge");
		name("코토부키야", "코토부키야", "kotobukiya");
		name("반프레스토", "반프레스토", "banpresto");
		name("반다이", "반다이 ?남코", "반다이 ?스피리츠", "반다이", "bandai");
		name("메가하우스", "메가 ?하우스", "megahouse");
		name("타이토", "타이토", "taito");
		name("세가", "세가", "\\bsega\\b");
		name("후류", "후류", "furyu", "f:nex");
		name("알터", "알터", "\\balter\\b");
		name("애니플렉스", "애니플렉스", "aniplex");
		name("핫토이", "핫토이", "hot toys?");
		name("쓰리제로", "쓰리제로", "three ?zero");
		name("타카라토미", "타카라 ?토미", "takara ?tomy");
		name("유니온크리에이티브", "유니온 ?크리에이티브", "union creative");
		name("프리잉", "프리잉", "freeing");
		name("메디코스", "메디코스", "medicos");
		name("벨파인", "벨파인", "bellfine");
		name("플럼", "플럼", "\\bplum\\b", "pulchra");
		name("카도카와", "카도카와", "kadokawa", "kdcolle");
		name("시스템서비스", "시스템 ?서비스", "system service");
		name("에이팩스", "에이팩스", "\\bapex\\b");
		name("미토스", "미토스", "\\bmyethos\\b");
		name("에몬토이즈", "에몬 ?토이즈", "emontoys");
		name("하비사쿠라", "하비 ?사쿠라", "hobby sakura");
		name("엔소토이즈", "엔소 ?토이즈", "ensoutoys");
		name("베어판다", "베어 ?판다", "bearpanda");
		name("리멘트", "리멘트", "re-?ment");
		name("프라임1스튜디오", "프라임 ?1 ?스튜디오", "prime ?1 ?studio");
		name("크레넬", "크레넬", "클레이넬", "claynel");
		name("아마쿠니", "아마쿠니", "amakuni");
		name("펫", "\\[펫\\]", "\\bphat!?\\b");
		name("윙", "\\[윙\\]", "\\bwing\\b");
		name("Animester", "animester", "애니메스터");

		line("굿스마일컴퍼니", "pop up parade", "팝업 ?퍼레이드", "넨도로이드");
		line("맥스팩토리", "\\bfigma\\b", "피그마");
		line("메가하우스", "look ?up", "룩업", "g\\.e\\.m", "\\bgem ?시리즈", "precious ?gem", "\\bggg\\b",
				"코스모 ?플리트", "portrait\\.of\\.pirates", "variable action");
		line("코토부키야", "artfx", "프레임 ?암즈", "메가미 ?디바이스");
		line("반프레스토", "q ?posket", "큐포스켓", "월드 ?콜렉터블", "\\bdxf\\b", "그란디스타", "그랜디스타", "grandista", "maximatic", "바이브레이션 ?스타즈",
				"masterlise", "king of artist", "big sofvimates", "glitter ?& ?glamours", "match makers", "제일복권",
				"이치방쿠지", "치비구루미");
		line("반다이", "s\\.h\\.figuarts", "shfiguarts", "figuarts", "robot魂", "초합금", "메탈 ?빌드", "진골조");
		line("후류", "누들 ?스토퍼", "trio-try-it", "트리오 ?트라이잇", "bicute", "익시드 ?크리에이티브", "tenitol");
		line("세가", "luminasta", "루미나스타", "\\bspm\\b", "xstellar", "figurizm", "xrosslink", "yumemirize",
				"츄코렛", "프리미엄 ?피규어");
		line("타이토", "coreful", "코어풀", "\\bamp\\+?", "desktop cute", "moflock", "\\baerial\\b", "artist masterpiece");
		line("애니플렉스", "conofig");
		line("시스템서비스", "\\bvivit\\b");
	}

	private Makers() {
	}

	/** @return 제조사 이름. 알 수 없으면 null */
	public static String fromTitle(String title) {
		String text = title.toLowerCase(Locale.ROOT);
		for (Rule rule : NAMES) {
			if (rule.pattern().matcher(text).find()) {
				return rule.maker();
			}
		}
		for (Rule rule : LINES) {
			if (rule.pattern().matcher(text).find()) {
				return rule.maker();
			}
		}
		return null;
	}

	/**
	 * 쇼핑몰이 제조사 칸에 적어 준 값을 정리한다. 아는 이름이면 통일된 표기로, 모르는 이름이면 적힌 그대로 쓴다.
	 *
	 * @return 비어 있으면 null
	 */
	public static String canonical(String shopMaker) {
		if (shopMaker == null || shopMaker.isBlank()) {
			return null;
		}
		String text = shopMaker.toLowerCase(Locale.ROOT);
		for (Rule rule : NAMES) {
			if (rule.pattern().matcher(text).find()) {
				return rule.maker();
			}
		}
		String cleaned = shopMaker.strip();
		return cleaned.length() > 50 ? cleaned.substring(0, 50) : cleaned;
	}

}
