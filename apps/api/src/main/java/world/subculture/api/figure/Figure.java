package world.subculture.api.figure;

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

import world.subculture.api.catalog.Work;

/**
 * 피규어(또는 넨도로이드 돌) 한 종. 여러 쇼핑몰(또는 한 쇼핑몰의 예약·재판 상품)에 흩어진 같은 피규어의 상품을 하나로 묶는다.
 *
 * 이름·사진·최저가·판매처 수는 묶인 상품에서 계산해 적어 둔 값이고 {@link FigureLinker}가 크롤링 뒤에 갱신한다.
 * 묶인 상품이 모두 내려가도 행은 남긴다. 사용자의 기록이 이 ID를 가리키기 때문이다.
 */
@Entity
@Table(name = "figure",
		indexes = { @Index(name = "idx_figure_work", columnList = "work_id"),
				@Index(name = "idx_figure_latest", columnList = "latest_seen_at"),
				@Index(name = "idx_figure_min_price", columnList = "min_price") })
public class Figure {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	/** 넨도로이드 돌(본체·의상·부품)은 번호가 없어 넨도 도감에 못 들어가므로 여기서 따로 구분한다. */
	public enum Kind {

		FIGURE, NENDOROID_DOLL

	}

	/** 종류가 생기기 전에 만든 행은 null이고, 다음에 묶을 때 채워진다. */
	@Enumerated(EnumType.STRING)
	@Column(length = 20)
	private Kind kind;

	@Column(nullable = false, length = 500)
	private String name;

	@Column(name = "image_url", length = 1000)
	private String imageUrl;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "work_id")
	private Work work;

	/** 지금 파는 상품 중 가장 싼 가격(원). 예약금만 받는 상품은 다른 가격이 없을 때만 쓴다. */
	@Column(name = "min_price")
	private Integer minPrice;

	/** 파는 곳이 모두 품절인지. 이때 minPrice는 품절되기 전의 값이다. 다시 묶기 전의 행은 null이다. */
	@Column(name = "sold_out")
	private Boolean soldOut;

	/** 묶인 상품 수. 0이면 지금 파는 곳이 없어 목록에서 빠진다. */
	@Column(name = "offer_count", nullable = false)
	private int offerCount;

	@Column(name = "shop_count", nullable = false)
	private int shopCount;

	/** 묶인 상품명을 모두 이어 붙인 소문자 문자열. 어느 쇼핑몰의 표기로 찾아도 걸리게 한다. */
	@Column(name = "search_text", nullable = false, length = 2000)
	private String searchText;

	/** 묶인 상품 중 가장 최근에 처음 수집된 시각. "새로 들어온 순" 정렬에 쓴다. */
	@Column(name = "latest_seen_at", nullable = false)
	private Instant latestSeenAt;

	protected Figure() {
	}

	public Figure(Instant now) {
		this.name = "";
		this.searchText = "";
		this.latestSeenAt = now;
	}

	public void describe(Kind kind, String name, String imageUrl, Work work, String searchText) {
		this.kind = kind;
		this.name = name;
		this.imageUrl = imageUrl;
		this.work = work;
		this.searchText = searchText;
	}

	public void summarize(Integer minPrice, boolean soldOut, int offerCount, int shopCount, Instant latestSeenAt) {
		this.minPrice = minPrice;
		this.soldOut = soldOut;
		this.offerCount = offerCount;
		this.shopCount = shopCount;
		this.latestSeenAt = latestSeenAt;
	}

	/** 파는 곳이 없어졌다. 이름과 사진은 기록 화면을 위해 남긴다. */
	public void markUnavailable() {
		this.minPrice = null;
		this.soldOut = false;
		this.offerCount = 0;
		this.shopCount = 0;
	}

	public Long getId() {
		return id;
	}

	public Kind getKind() {
		return kind != null ? kind : Kind.FIGURE;
	}

	public String getName() {
		return name;
	}

	public String getImageUrl() {
		return imageUrl;
	}

	public Work getWork() {
		return work;
	}

	public Integer getMinPrice() {
		return minPrice;
	}

	public boolean isSoldOut() {
		return Boolean.TRUE.equals(soldOut);
	}

	public int getOfferCount() {
		return offerCount;
	}

	public int getShopCount() {
		return shopCount;
	}

	public Instant getLatestSeenAt() {
		return latestSeenAt;
	}

}
