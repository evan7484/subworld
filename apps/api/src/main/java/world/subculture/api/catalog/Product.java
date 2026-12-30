package world.subculture.api.catalog;

import java.time.Instant;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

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

import world.subculture.api.figure.Figure;

/** 쇼핑몰에서 수집한 상품 한 건. 구매는 {@code productUrl}의 원 사이트에서 이뤄진다. */
@Entity
@Table(name = "product",
		uniqueConstraints = @UniqueConstraint(name = "uk_product_source_external", columnNames = { "source", "external_id" }),
		indexes = {
				@Index(name = "idx_product_work_type", columnList = "work_id, type"),
				@Index(name = "idx_product_type", columnList = "type"),
				@Index(name = "idx_product_last_seen", columnList = "last_seen_at"),
				@Index(name = "idx_product_nendoroid", columnList = "nendoroid_number"),
				@Index(name = "idx_product_figure", columnList = "figure_id"),
				@Index(name = "idx_product_maker", columnList = "maker"),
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

	/** H2가 고정된 ENUM 컬럼을 만들면 종류를 늘릴 수 없어서 문자열로 둔다. 예전 컬럼은 시작할 때 ddl-auto가 바꾼다. */
	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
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

	/** 마지막으로 봤을 때 품절이었는지. 알 수 없으면 null. */
	@Column(name = "sold_out")
	private Boolean soldOut;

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

	/** 제조사 ({@link Makers}). 굿즈·음반처럼 알 수 없으면 null. */
	@Column(length = 50)
	private String maker;

	/** 피규어의 대분류. 피규어가 아니거나 상품명으로 가릴 수 없으면 null. */
	@Enumerated(EnumType.STRING)
	@Column(name = "figure_class", length = 20)
	private FigureClass figureClass;

	/** 이 상품이 속한 피규어 묶음. 피규어가 아니거나 넨도로이드면 null. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "figure_id")
	private Figure figure;

	/** 관리자가 묶음을 직접 정했는지. 그러면 자동으로 다시 묶지 않는다. 예전에 수집한 행은 null이다. */
	@Column(name = "figure_locked")
	private Boolean figureLocked;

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

	/**
	 * 상품명에서 제조사와 피규어 분류를 다시 읽는다.
	 *
	 * @param shopMaker 쇼핑몰이 따로 적어 준 제조사. 없으면 null이고, 그때는 전에 알던 값을 버리지 않는다
	 */
	public void classify(String shopMaker) {
		String known = Makers.canonical(shopMaker);
		String fromTitle = Makers.fromTitle(title);
		this.maker = known != null ? known : fromTitle != null ? fromTitle : this.maker;
		this.figureClass = type == ProductType.FIGURE ? FigureClass.fromTitle(title, this.maker) : null;
	}

	public void setSoldOut(Boolean soldOut) {
		this.soldOut = soldOut;
	}

	public boolean isSoldOut() {
		return Boolean.TRUE.equals(soldOut);
	}

	public String getMaker() {
		return maker;
	}

	public FigureClass getFigureClass() {
		return figureClass;
	}

	public void setFigure(Figure figure, boolean locked) {
		this.figure = figure;
		this.figureLocked = locked;
	}

	public Figure getFigure() {
		return figure;
	}

	public boolean isFigureLocked() {
		return Boolean.TRUE.equals(figureLocked);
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
