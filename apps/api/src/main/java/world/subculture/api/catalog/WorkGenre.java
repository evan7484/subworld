package world.subculture.api.catalog;

/**
 * 작품의 장르 대분류. 여러 매체로 나온 작품은 팬에게 가장 널리 알려진 매체로 정한다
 * (만화 원작이라도 애니메이션으로 유명하면 ANIME, 게임 원작 애니메이션은 GAME).
 */
public enum WorkGenre {

	ANIME("애니메이션"), GAME("게임"), VTUBER("버튜버"), COMIC("만화·소설"), TOKUSATSU("특촬"), MOVIE("영화·해외"),
	ETC("기타");

	private final String label;

	WorkGenre(String label) {
		this.label = label;
	}

	public String label() {
		return label;
	}

}
