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
				@Index(name = "idx_product_last_seen", columnList = "last_seen_at") })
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

	@Column(name = "image_url", length = 1000)
	private String imageUrl;

	/** 실제 판매처 이름. 여러 판매처를 묶어 주는 소스(네이버쇼핑)에서만 채운다. */
	@Column(length = 100)
	private String seller;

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

	public void update(String title, ProductType type, String subCategory, Integer price, String imageUrl,
			String productUrl, String seller, Work work, Instant now) {
		this.seller = seller;
		this.title = title;
		this.type = type;
		this.subCategory = subCategory;
		this.price = price;
		this.imageUrl = imageUrl;
		this.productUrl = productUrl;
		this.work = work;
		this.lastSeenAt = now;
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

	public String getSeller() {
		return seller;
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
}
