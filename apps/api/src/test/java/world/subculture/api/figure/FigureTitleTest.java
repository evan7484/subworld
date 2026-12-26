package world.subculture.api.figure;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class FigureTitleTest {

	@Test
	void dropsShopTagsMakerAndWorkTitle() {
		FigureTitle a = FigureTitle.parse("POP UP PARADE 토키토 무이치로", "귀멸의 칼날");
		FigureTitle b = FigureTitle.parse("[입고완료] 팝업퍼레이드귀멸의칼날 토키토무이치로", "귀멸의 칼날");
		assertThat(a.text()).isEqualTo("popupparade토키토무이치로");
		assertThat(b.text()).isEqualTo(a.text());

		FigureTitle c = FigureTitle.parse("굿스마일 컴퍼니 (G.S.C) POP UP PARADE 팝업퍼레이드 두근두근 문예부 나츠키",
				"두근두근 문예부");
		assertThat(c.text()).isEqualTo("popupparade나츠키");
	}

	@Test
	void reissueAndPreorderAreTheSameName() {
		FigureTitle plain = FigureTitle.parse("BIG SOFVIMATES 부리부리 대마왕", null);
		FigureTitle reissue = FigureTitle.parse("[27년5월입고] BIG SOFVIMATES 부리부리 대마왕 (재판)", null);
		assertThat(reissue.text()).isEqualTo(plain.text());
		assertThat(reissue.display()).isEqualTo("BIG SOFVIMATES 부리부리 대마왕 (재판)");
	}

	@Test
	void versionMarksSurvive() {
		assertThat(FigureTitle.parse("큐포스켓 아냐 포저 Ⅲ A Ver.", null).marks()).containsExactlyInAnyOrder("iii", "a");
		assertThat(FigureTitle.parse("알베도 바니 Ver. 1/7", null).marks()).containsExactly("s7");
		assertThat(FigureTitle.parse("AMP+ 피규어 하츠네 미쿠 유키미쿠 올스타 2021ver.", null).marks())
			.containsExactly("2021ver");
		assertThat(FigureTitle.parse("AMP+ 피규어 유키 미쿠 ALL STARS 2019 Ver.", null).marks()).containsExactly("2019");
		// 끝의 네 자리 숫자는 쇼핑몰 관리 번호다. 연도처럼 생긴 것은 남긴다.
		FigureTitle coded = FigureTitle.parse("[예약판매] 귀멸의칼날 아카자 크레넬 4106", "귀멸의 칼날");
		assertThat(coded.marks()).isEmpty();
		assertThat(coded.display()).isEqualTo("귀멸의칼날 아카자 크레넬");
		assertThat(FigureTitle.parse("하츠네 미쿠 매지컬 미라이 2023", null).marks()).containsExactly("2023");
	}

	@Test
	void wordOrderIsPartOfTheName() {
		assertThat(FigureTitle.parse("MATCH MAKERS 베지터 ( VS 손오공)", null).text())
			.isNotEqualTo(FigureTitle.parse("MATCH MAKERS 손오공 ( VS 베지터)", null).text());
	}

	@Test
	void depositListingIsFlagged() {
		FigureTitle deposit = FigureTitle.parse("유미아 리스펠트 물놀이 Ver. 1/6 (예약금결제)", null);
		assertThat(deposit.deposit()).isTrue();
		assertThat(deposit.display()).isEqualTo("유미아 리스펠트 물놀이 Ver. 1/6");
		assertThat(deposit.text()).isEqualTo(FigureTitle.parse("유미아 리스펠트 물놀이 Ver. 1/6", null).text());
	}

}
