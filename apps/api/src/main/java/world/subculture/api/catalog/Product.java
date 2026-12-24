package world.subculture.api.catalog;

import java.time.Instant;

import jakarta.persistence.Column;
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

/** 쇼핑몰에서 수집한 상품 한 건. 구매는 {@code productUrl}의 원 사이트에서 이뤄진다. */
@Entity
@Table(name = "product",
		uniqueConstraints = @UniqueConstraint(name = "uk_product_source_external", columnNames = { "source", "external_id" }),
		indexes = {
				@Index(name = "idx_product_work_type", columnList = "work_id, type"),
				@Index(name = "idx_product_type", columnList = "type"),
				@Index(name = "idx_product_last_seen", columnList = "last_seen_at"),
				@Index(name = "idx_product_nendoroid", columnList = "nendoroid_number"),
				@Index(name = "idx_product_release_month", columnList = "release_month"),
				@Index(name = "idx_product_price_changed", columnList = "price_changed_at") })
public class Product {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 50)
	private String source;

	@Column(name = "external_id", nullable = false, length = 100)
	private String externalId;

	@Column(nullable = false, length = 500)
	private String title;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ProductType type;

	/** 굿즈 세부 분류(뱃지, 아크릴 등). 없을 수 있다. */
	@Column(name = "sub_category", length = 50)
	private String subCategory;

	/** 원화 가격. 가격을 못 읽었으면 null. */
	private Integer price;

	/** 가격이 마지막으로 바뀌기 직전의 가격. 바뀐 적이 없으면 null. */
	@Column(name = "previous_price")
	private Integer previousPrice;

	@Column(name = "price_changed_at")
	private Instant priceChangedAt;

	/** 상품명에서 읽은 발매(입고) 예정 월, "2027-07" 형식. 정렬과 범위 비교가 문자열로 된다. */
	@Column(name = "release_month", length = 7)
	private String releaseMonth;

	/** 상품명에 예약 표시가 있는지. 예전에 수집한 행은 null이다. */
	private Boolean preorder;

	/** 상품명에서 읽은 넨도로이드 번호 ("407", "167b"). 넨도로이드가 아니면 null. */
	@Column(name = "nendoroid_number", length = 10)
	private String nendoroidNumber;

	@Column(name = "image_url", length = 1000)
	private String imageUrl;

	@Column(name = "product_url", nullable = false, length = 1000)
	private String productUrl;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "work_id")
	private Work work;

	@Column(name = "first_seen_at", nullable = false)
	private Instant firstSeenAt;

	@Column(name = "last_seen_at", nullable = false)
	private Instant lastSeenAt;

	protected Product() {
	}

	public Product(String source, String externalId, Instant now) {
		this.source = source;
		this.externalId = externalId;
		this.firstSeenAt = now;
		this.lastSeenAt = now;
	}

	/** @return 가격 기록을 새로 남겨야 하면 true (가격을 처음 읽었거나 지난 수집과 달라졌을 때) */
	public boolean update(String title, ProductType type, String subCategory, Integer price, String imageUrl,
			String productUrl, Work work, ReleaseInfo release, Instant now) {
		boolean priceChanged = price != null && !price.equals(this.price);
		if (priceChanged && this.price != null) {
			this.previousPrice = this.price;
			this.priceChangedAt = now;
		}
		applyRelease(release);
		this.title = title;
		this.type = type;
		this.subCategory = subCategory;
		// 이번에 가격을 못 읽었으면 마지막으로 확인한 가격을 남겨 둔다.
		this.price = price != null ? price : this.price;
		this.imageUrl = imageUrl;
		this.productUrl = productUrl;
		this.work = work;
		this.lastSeenAt = now;
		return priceChanged;
	}

	public void applyRelease(ReleaseInfo release) {
		this.releaseMonth = release.month() != null ? release.month().toString() : null;
		this.preorder = release.preorder();
	}

	public void setNendoroidNumber(String nendoroidNumber) {
		this.nendoroidNumber = nendoroidNumber;
	}

	public String getNendoroidNumber() {
		return nendoroidNumber;
	}

	public void setWork(Work work) {
		this.work = work;
	}

	public Long getId() {
		return id;
	}

	public String getSource() {
		return source;
	}

	public String getExternalId() {
		return externalId;
	}

	public String getTitle() {
		return title;
	}

	public ProductType getType() {
		return type;
	}

	public String getSubCategory() {
		return subCategory;
	}

	public Integer getPrice() {
		return price;
	}

	public String getImageUrl() {
		return imageUrl;
	}

	public String getProductUrl() {
		return productUrl;
	}

	public Work getWork() {
		return work;
	}

	public Instant getFirstSeenAt() {
		return firstSeenAt;
	}

	public Instant getLastSeenAt() {
		return lastSeenAt;
	}

	public Integer getPreviousPrice() {
		return previousPrice;
	}

	public Instant getPriceChangedAt() {
		return priceChangedAt;
	}

	public String getReleaseMonth() {
		return releaseMonth;
	}

	public boolean isPreorder() {
		return Boolean.TRUE.equals(preorder);
	}
}
