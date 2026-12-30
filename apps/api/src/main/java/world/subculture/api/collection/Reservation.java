package world.subculture.api.collection;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * 예약한 것에 더 적는 내용. 받은 뒤(보유)에도 남겨 둔다. 모두 비어 있으면 JPA가 null로 돌려준다.
 */
@Embeddable
public class Reservation {

	/** 구매처. 우리가 모으는 쇼핑몰이 아닐 수 있어 이름을 그대로 적는다. */
	@Column(length = 50)
	private String shop;

	/** 발매 예정 월 "2027-03" */
	@Column(name = "expected_month", length = 7)
	private String releaseMonth;

	/** 사용자가 발매월을 직접 적었는지. 그러면 쇼핑몰의 발매월로 바꾸지 않는다. */
	@Column(name = "month_by_hand")
	private Boolean releaseByHand;

	/** 미리 낸 돈(원). 개당이 아니라 합계다. */
	private Integer deposit;

	protected Reservation() {
	}

	public Reservation(String shop, String releaseMonth, boolean releaseByHand, Integer deposit) {
		this.shop = shop;
		this.releaseMonth = releaseMonth;
		this.releaseByHand = releaseByHand ? true : null;
		this.deposit = deposit;
	}

	public String getShop() {
		return shop;
	}

	public String getReleaseMonth() {
		return releaseMonth;
	}

	public boolean isReleaseByHand() {
		return Boolean.TRUE.equals(releaseByHand);
	}

	public Integer getDeposit() {
		return deposit;
	}
}
