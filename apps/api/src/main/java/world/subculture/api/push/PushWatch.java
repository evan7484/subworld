package world.subculture.api.push;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** 한 브라우저가 소식을 기다리는 도감 한 종과, 마지막으로 알린 때의 상태. */
@Entity
@Table(name = "push_watch", uniqueConstraints = @UniqueConstraint(name = "uk_push_watch",
		columnNames = { "subscription_id", "item_key" }))
public class PushWatch {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "subscription_id", nullable = false)
	private Long subscriptionId;

	/** "n:2996" (넨도로이드 번호) 또는 "f:26270" (피규어 ID) */
	@Column(name = "item_key", nullable = false, length = 30)
	private String itemKey;

	/** 찜이면 true. false면 예약한 것이라 발매만 알린다. */
	@Column(nullable = false)
	private boolean wish;

	/** 견줄 가격. 파는 곳이 없으면 null */
	@Column(name = "last_price")
	private Integer lastPrice;

	/** 지난번에 봤을 때 모든 곳이 품절이었는지. 파는 곳을 본 적이 없으면 null */
	@Column(name = "sold_out")
	private Boolean soldOut;

	@Column(name = "restock_told_at")
	private Instant restockToldAt;

	/** 발매를 알린 월 ("2027-05") */
	@Column(name = "release_told", length = 7)
	private String releaseTold;

	protected PushWatch() {
	}

	public PushWatch(Long subscriptionId, String itemKey, boolean wish, Integer lastPrice, Boolean soldOut) {
		this.soldOut = soldOut;
		this.subscriptionId = subscriptionId;
		this.itemKey = itemKey;
		this.wish = wish;
		this.lastPrice = lastPrice;
	}

	public void setWish(boolean wish) {
		this.wish = wish;
	}

	public Boolean getSoldOut() {
		return soldOut;
	}

	public void setSoldOut(Boolean soldOut) {
		this.soldOut = soldOut;
	}

	public Instant getRestockToldAt() {
		return restockToldAt;
	}

	public void setRestockToldAt(Instant restockToldAt) {
		this.restockToldAt = restockToldAt;
	}

	public void setLastPrice(Integer lastPrice) {
		this.lastPrice = lastPrice;
	}

	public void setReleaseTold(String releaseTold) {
		this.releaseTold = releaseTold;
	}

	public Long getSubscriptionId() {
		return subscriptionId;
	}

	public String getItemKey() {
		return itemKey;
	}

	public boolean isWish() {
		return wish;
	}

	public Integer getLastPrice() {
		return lastPrice;
	}

	public String getReleaseTold() {
		return releaseTold;
	}
}
