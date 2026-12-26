package world.subculture.api.figure;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import world.subculture.api.figure.FigureGrouper.Item;

class FigureGrouperTest {

	private static final String WORK = "강철의 연금술사";

	private final List<Item> items = new ArrayList<>();

	private long add(String source, String title, Long workId, Integer price) {
		long id = items.size() + 1;
		items.add(new Item(id, source, FigureTitle.parse(title, workId != null ? WORK : null), workId, price));
		return id;
	}

	private Set<Set<Long>> groups() {
		// 흔한 조각을 가볍게 치려면 견줄 상품이 어느 정도 있어야 한다.
		for (String name : List.of("킴블리", "그리드", "스카", "호엔하임", "이즈미", "윈리", "올리비에", "글러트니")) {
			add("figurepresso", "POP UP PARADE " + name, 1L, 40000 + name.length());
		}
		return FigureGrouper.group(items)
			.stream()
			.map(g -> g.stream().map(Item::id).collect(Collectors.toSet()))
			.filter(g -> g.stream().anyMatch(id -> id <= mine))
			.collect(Collectors.toSet());
	}

	private long mine;

	@Test
	void sameNameInOneShopIsOneFigureUnlessPricesAreFarApart() {
		long a = add("figurepresso", "사쿠라 쿄코", 1L, 21000);
		long b = add("figurepresso", "사쿠라 쿄코 피규어", 1L, 23000);
		long c = add("figurepresso", "사쿠라 쿄코", 1L, 93300);
		long deposit = add("figurepresso", "사쿠라 쿄코 (예약금결제)", 1L, 18660);
		mine = deposit;
		assertThat(groups()).containsExactlyInAnyOrder(Set.of(a, b), Set.of(c, deposit));
	}

	@Test
	void sameNameInDifferentWorksStaysApart() {
		long a = add("figurepresso", "월드 콜렉터블 피규어 Vol.2 전 6종 세트", 1L, 60000);
		long b = add("figurepresso", "월드 콜렉터블 피규어 Vol.2 전 6종 세트", 2L, 66000);
		mine = b;
		assertThat(groups()).containsExactlyInAnyOrder(Set.of(a), Set.of(b));
	}

	@Test
	void similarNamesAcrossShopsMerge() {
		long a = add("figurepresso", "POP UP PARADE 로이 머스탱", 1L, 40000);
		long b = add("maniahouse", "[입고완료] POP UP PARADE 강철의연금술사 로이머스탱 팝업퍼레이드", 1L, 40000);
		long c = add("figurefarm", "[입고완료] 강철의 연금술사 굿스마일컴퍼니 POP UP PARADE 피규어 로이 머스탱 (재판)", 1L, 46000);
		mine = c;
		assertThat(groups()).containsExactly(Set.of(a, b, c));
	}

	@Test
	void sharedProductLineAloneIsNotEnough() {
		long a = add("figurepresso", "POP UP PARADE 엔비", 1L, 65000);
		long b = add("figurefarm", "[입고완료] 강철의 연금술사 굿스마일컴퍼니 POP UP PARADE 러스트", 1L, 47800);
		mine = b;
		assertThat(groups()).containsExactlyInAnyOrder(Set.of(a), Set.of(b));
	}

	@Test
	void differentVersionOrPriceOrSameShopBlocksMerging() {
		long v2021 = add("figurepresso", "AMP+ 하츠네 미쿠 유키미쿠 올스타 2021ver.", 1L, 27000);
		long v2023 = add("comics-art", "타이토 (TAITO) AMP+ 피규어 하츠네 미쿠 유키미쿠 올스타 2023ver.", 1L, 27000);
		long cheap = add("figurepresso", "에드워드 엘릭 은시계", 1L, 30000);
		long pricey = add("maniahouse", "[입고완료] 에드워드엘릭 은시계", 1L, 190000);
		long sameShopA = add("figurepresso", "알폰스 엘릭 갑옷", 1L, 50000);
		long sameShopB = add("figurepresso", "알폰스 엘릭 갑옷 한정색", 1L, 50000);
		mine = sameShopB;
		assertThat(groups()).containsExactlyInAnyOrder(Set.of(v2021), Set.of(v2023), Set.of(cheap), Set.of(pricey),
				Set.of(sameShopA), Set.of(sameShopB));
	}

}
