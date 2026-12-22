package world.subculture.api.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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

	public int getProductCount() {
		return productCount;
	}
}
