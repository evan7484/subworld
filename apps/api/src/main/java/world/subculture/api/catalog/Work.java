package world.subculture.api.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** 작품(IP). 여러 쇼핑몰의 상품이 하나의 작품 아래로 모인다. */
@Entity
@Table(name = "work")
public class Work {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private String title;

	/** {@link TextKeys#normalize} 결과. 사이트 간 작품 매칭 키. */
	@Column(name = "norm_key", nullable = false, unique = true)
	private String normKey;

	@Column(name = "image_url", length = 1000)
	private String imageUrl;

	@Column(name = "product_count", nullable = false)
	private int productCount;

	/** 장르 대분류. 아직 정하지 않았으면 null. */
	@Enumerated(EnumType.STRING)
	@Column(length = 20)
	private WorkGenre genre;

	/** 관리자가 장르를 직접 정했는지(지운 것 포함). 그러면 추정값으로 덮어쓰지 않는다. 예전 행은 null이다. */
	@Column(name = "genre_manual")
	private Boolean genreManual;

	/** 관리자가 대표 사진을 직접 골랐는지. 그러면 자동으로 바꾸지 않는다. 예전 행은 null이다. */
	@Column(name = "image_manual")
	private Boolean imageManual;

	protected Work() {
	}

	public Work(String title, String normKey) {
		this.title = title;
		this.normKey = normKey;
	}

	public Long getId() {
		return id;
	}

	public String getTitle() {
		return title;
	}

	public String getNormKey() {
		return normKey;
	}

	public String getImageUrl() {
		return imageUrl;
	}

	public void setImageUrl(String imageUrl) {
		this.imageUrl = imageUrl;
	}

	/** 관리자가 고른 사진. 자동으로 고르는 {@link WorkCovers}가 바꾸지 않는다. */
	public void editImage(String imageUrl) {
		this.imageUrl = imageUrl;
		this.imageManual = true;
	}

	/** 관리자가 고른 것을 거두고 다시 자동에 맡긴다. */
	public void releaseImage() {
		this.imageManual = false;
	}

	public void applyAutoImage(String imageUrl) {
		if (!isImageManual()) {
			this.imageUrl = imageUrl;
		}
	}

	public boolean isImageManual() {
		return Boolean.TRUE.equals(imageManual);
	}

	public int getProductCount() {
		return productCount;
	}

	public WorkGenre getGenre() {
		return genre;
	}

	void rename(String title, String normKey) {
		this.title = title;
		this.normKey = normKey;
	}

	/** 합쳐져 사라질 작품에 관리자가 정해 둔 것이 있으면 이어받는다. */
	void inheritManual(Work other) {
		if (Boolean.TRUE.equals(other.genreManual) && !Boolean.TRUE.equals(genreManual)) {
			editGenre(other.genre);
		}
		if (other.isImageManual() && !isImageManual()) {
			editImage(other.imageUrl);
		}
	}

	/** 관리자가 직접 정한다. null이면 장르 없음으로 두고, 추정값도 다시 채우지 않는다. */
	public void editGenre(WorkGenre genre) {
		this.genre = genre;
		this.genreManual = true;
	}

	/** 작품명으로 추정한 값. 관리자가 정한 값이 있으면 건드리지 않는다. */
	public void applyGuessedGenre(WorkGenre guess) {
		if (!Boolean.TRUE.equals(genreManual) && guess != null) {
			this.genre = guess;
		}
	}

	/** 장르가 추정값인지. 관리자가 확인하기 전까지는 틀릴 수 있다. */
	public boolean isGenreGuessed() {
		return genre != null && !Boolean.TRUE.equals(genreManual);
	}
}
