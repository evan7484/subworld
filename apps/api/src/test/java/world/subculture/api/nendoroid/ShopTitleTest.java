package world.subculture.api.nendoroid;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ShopTitleTest {

	@Test
	void readsNumberAndKoreanName() {
		assertThat(ShopTitle.parse("[입고완료][굿스마일컴퍼니] 킬라킬 넨도로이드 No.407 마토이 류코"))
			.contains(new ShopTitle("407", "마토이 류코", true));
		assertThat(ShopTitle.parse("넨도로이드 No.1560 덴지 (재판)")).contains(new ShopTitle("1560", "덴지", true));
		assertThat(ShopTitle.parse("넨도로이드 베이직 No.2839 캐릭터 보컬 시리즈 01: 하츠네 미쿠 3.0 (재판)"))
			.contains(new ShopTitle("2839", "캐릭터 보컬 시리즈 01: 하츠네 미쿠 3.0", true));
	}

	@Test
	void normalizesNumberLikeTheIndex() {
		// 색인은 "167b", "027a", "001"처럼 적는다.
		assertThat(ShopTitle.parse("동방 Project 넨도로이드 No.167-B 햇볕에 그을린 치르노").orElseThrow().number())
			.isEqualTo("167b");
		assertThat(ShopTitle.parse("넨도로이드 No.27a 하츠네 미쿠").orElseThrow().number()).isEqualTo("027a");
		assertThat(ShopTitle.parse("넨도로이드 No.1 네코 알퀘이드").orElseThrow().number()).isEqualTo("001");
	}

	@Test
	void marksMixedTitlesAsNotClean() {
		// DX판은 기본판과 다른 번호로 본다.
		assertThat(ShopTitle.parse("선검기협전 넨도로이드 No.1118-DX 조령아 DX Ver."))
			.contains(new ShopTitle("1118-dx", "조령아 DX Ver.", true));
		// 작품명이 섞인 표기는 다른 후보가 없을 때만 쓴다.
		assertThat(ShopTitle.parse("[예약판매] 넨도로이드 1894 길티기어 램리썰발렌타인 재판"))
			.contains(new ShopTitle("1894", "길티기어 램리썰발렌타인", false));
	}

	@Test
	void ignoresProductsWithoutNumber() {
		assertThat(ShopTitle.parse("넨도로이드 돌 이카리 신지")).isEmpty();
		assertThat(ShopTitle.parse("넨도로이드 플러스 러버 마스코트 히나타 쇼요")).isEmpty();
		assertThat(ShopTitle.parse("[입고완료][펫] 넨도로이드 플레이 세트 #02 일본의 생활 A 식탁 세트 (재판)")).isEmpty();
	}
}
