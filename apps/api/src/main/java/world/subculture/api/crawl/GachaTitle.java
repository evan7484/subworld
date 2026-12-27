package world.subculture.api.crawl;

import java.util.regex.Pattern;

/** 상품명에서 가챠(캡슐토이)인지와 무엇을 파는지(랜덤 한 개, 고른 한 개, 세트)를 읽는다. */
final class GachaTitle {

	/** 그냥 "캡슐"은 드래곤볼의 호이포이 캡슐처럼 다른 뜻일 수 있어 "(캡슐)"과 "캡슐토이"만 본다. */
	private static final Pattern GACHA = Pattern.compile("(?i)가챠|가샤[폰퐁]|gashapon|캡슐\\s?토이|[(\\[]캡슐[)\\]/]");

	private static final Pattern SET = Pattern.compile("풀\\s?세트|풀셋|\\d+\\s?종\\s?세트");

	private static final Pattern CHOICE = Pattern.compile("선택\\s?가능|옵션\\s?선택");

	private static final Pattern RANDOM = Pattern.compile("랜덤");

	private static final Pattern CANDY = Pattern.compile("식완");

	private GachaTitle() {
	}

	static boolean isGacha(String title) {
		return GACHA.matcher(title).find();
	}

	/** 같은 가챠라도 랜덤 하나와 세트는 가격을 견줄 수 없어서 구분해 둔다. 적혀 있지 않으면 null. */
	static String packing(String title) {
		if (SET.matcher(title).find()) {
			return "세트";
		}
		if (CHOICE.matcher(title).find()) {
			return "선택 1개";
		}
		if (RANDOM.matcher(title).find()) {
			return "랜덤 1개";
		}
		return CANDY.matcher(title).find() ? "식완" : null;
	}
}
