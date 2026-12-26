package world.subculture.api.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class MakersTest {

	@Test
	void readsMakerNamesHoweverTheShopWritesThem() {
		assertThat(Makers.fromTitle("굿스마일 컴퍼니 (G.S.C) Figma 피그마 No.718 유키 미쿠")).isEqualTo("굿스마일컴퍼니");
		assertThat(Makers.fromTitle("[입고완료] 기동전사 건담 반다이남코 FW 건담 컨버지")).isEqualTo("반다이");
		assertThat(Makers.fromTitle("타이토 (TAITO) 보컬로이드 AMP+ 피규어 하츠네 미쿠")).isEqualTo("타이토");
		assertThat(Makers.fromTitle("[예약판매] GGG 기동전사건담 라크스클라인 메가하우스 3647")).isEqualTo("메가하우스");
	}

	@Test
	void fallsBackToProductLine() {
		assertThat(Makers.fromTitle("POP UP PARADE 로이 머스탱")).isEqualTo("굿스마일컴퍼니");
		assertThat(Makers.fromTitle("룩업 에드워드 엘릭")).isEqualTo("메가하우스");
		assertThat(Makers.fromTitle("큐포스켓 아냐 포저 A Ver.")).isEqualTo("반프레스토");
		assertThat(Makers.fromTitle("누들 스토퍼 피규어 칸로지 미츠리")).isEqualTo("후류");
		assertThat(Makers.fromTitle("봇치 더 록! 아크릴 스탠드 고토 히토리")).isNull();
	}

	@Test
	void shopMakerIsUnifiedOrKeptAsWritten() {
		assertThat(Makers.canonical("굿스마일컴퍼니")).isEqualTo("굿스마일컴퍼니");
		assertThat(Makers.canonical("Kotobukiya")).isEqualTo("코토부키야");
		assertThat(Makers.canonical(" 림랜드 ")).isEqualTo("림랜드");
		assertThat(Makers.canonical(" ")).isNull();
	}

	@Test
	void figureClassFollowsTheShopMenus() {
		assertThat(FigureClass.fromTitle("넨도로이드 No.2069 고토 히토리", null)).isEqualTo(FigureClass.NENDOROID);
		assertThat(FigureClass.fromTitle("POP UP PARADE 로이 머스탱", null)).isEqualTo(FigureClass.POP_UP_PARADE);
		assertThat(FigureClass.fromTitle("알베도 바니 Ver. 1/7", null)).isEqualTo(FigureClass.SCALE);
		assertThat(FigureClass.fromTitle("쓰리제로 1/6스케일 액션 피규어 루시", null)).isEqualTo(FigureClass.ACTION);
		assertThat(FigureClass.fromTitle("큐포스켓 아냐 포저 A Ver.", null)).isEqualTo(FigureClass.PRIZE);
		assertThat(FigureClass.fromTitle("룩업 에드워드 엘릭", null)).isEqualTo(FigureClass.MINI);
		assertThat(FigureClass.fromTitle("사쿠라 쿄코", "반프레스토")).isEqualTo(FigureClass.PRIZE);
		assertThat(FigureClass.fromTitle("사쿠라 쿄코", null)).isNull();
	}

}
