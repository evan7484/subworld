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

import world.subculture.api.collection.NendoroidRecord.Status;

/**
 * 사용자가 피규어 한 종에 남긴 기록.
 *
 * 피규어 묶음은 상품명으로 자동으로 만들어지고 다시 묶일 수 있다. 묶음이 달라져도 "무엇을 갖고 있다"는 기록이
 * 뜻을 잃지 않게, 외래 키로 묶지 않고 피규어 ID와 함께 이름·사진·작품명을 기록에 복사해 둔다.
 */
@Entity
@Table(name = "figure_record",
		uniqueConstraints = @UniqueConstraint(name = "uk_figure_record_user_figure",
				columnNames = { "user_id", "figure_id" }),
		indexes = @Index(name = "idx_figure_record_user", columnList = "user_id"))
public class FigureRecord {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id")
	private AppUser user;

	@Column(name = "figure_id", nullable = false)
	private Long figureId;

	@Column(nullable = false, length = 500)
	private String title;

	@Column(name = "image_url", length = 1000)
	private String imageUrl;

	@Column(length = 200)
	private String series;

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

	protected FigureRecord() {
	}

	public FigureRecord(AppUser user, Long figureId) {
		this.user = user;
		this.figureId = figureId;
	}

	public void describe(String title, String imageUrl, String series) {
		this.title = title;
		this.imageUrl = imageUrl;
		this.series = series;
	}

	public void update(Status status, int quantity, Integer pricePaid, LocalDate purchasedOn, String memo, Instant now) {
		this.status = status;
		this.quantity = quantity;
		this.pricePaid = pricePaid;
		this.purchasedOn = purchasedOn;
		this.memo = memo;
		this.updatedAt = now;
	}

	public Long getFigureId() {
		return figureId;
	}

	public String getTitle() {
		return title;
	}

	public String getImageUrl() {
		return imageUrl;
	}

	public String getSeries() {
		return series;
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
