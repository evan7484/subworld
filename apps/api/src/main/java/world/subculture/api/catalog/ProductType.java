package world.subculture.api.catalog;

/** 상품 종류. 화면의 "종류별 모아보기" 축이다. */
public enum ProductType {
	FIGURE("피규어"),
	GOODS("굿즈"),
	CD("CD"),
	LP("LP"),
	BLURAY("블루레이·DVD"),
	BOOK("도서"),
	APPAREL("의류"),
	ETC("기타");

	private final String label;

	ProductType(String label) {
		this.label = label;
	}

	public String label() {
		return label;
	}
}
