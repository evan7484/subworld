package world.subculture.api.collection;

import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import world.subculture.api.nendoroid.Nendoroid;

/** 사용자가 넨도로이드 한 종에 남긴 기록. 사용자와 넨도로이드 쌍마다 하나다. */
@Entity
@Table(name = "nendoroid_record",
		uniqueConstraints = @UniqueConstraint(name = "uk_record_user_nendoroid", columnNames = { "user_id", "nendoroid_id" }),
		indexes = @Index(name = "idx_record_user_status", columnList = "user_id, status"))
public class NendoroidRecord {

	public enum Status {
		OWNED, WISH, PREORDER
	}

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id")
	private AppUser user;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "nendoroid_id")
	private Nendoroid nendoroid;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private Status status;

	@Column(nullable = false)
	private int quantity;

	/** 개당 구매가(원). 적지 않았으면 null. */
	@Column(name = "price_paid")
	private Integer pricePaid;

	@Column(name = "purchased_on")
	private LocalDate purchasedOn;

	@Column(length = 500)
	private String memo;

	@Embedded
	private Reservation reservation;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected NendoroidRecord() {
	}

	public NendoroidRecord(AppUser user, Nendoroid nendoroid) {
		this.user = user;
		this.nendoroid = nendoroid;
	}

	public void update(Status status, int quantity, Integer pricePaid, LocalDate purchasedOn, String memo, Instant now) {
		this.status = status;
		this.quantity = quantity;
		this.pricePaid = pricePaid;
		this.purchasedOn = purchasedOn;
		this.memo = memo;
		this.updatedAt = now;
	}

	public Nendoroid getNendoroid() {
		return nendoroid;
	}

	public Status getStatus() {
		return status;
	}

	public int getQuantity() {
		return quantity;
	}

	public Integer getPricePaid() {
		return pricePaid;
	}

	public LocalDate getPurchasedOn() {
		return purchasedOn;
	}

	public String getMemo() {
		return memo;
	}

	/** 적은 것이 없으면 null. */
	public Reservation getReservation() {
		return reservation;
	}

	public void setReservation(Reservation reservation) {
		this.reservation = reservation;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}
}
