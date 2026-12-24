package world.subculture.api.catalog;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

/** 가격이 처음 확인됐거나 바뀐 시점의 기록. 같은 가격이 이어지는 동안은 새로 쌓지 않는다. */
@Entity
@Table(name = "price_point", indexes = @Index(name = "idx_price_point_product", columnList = "product_id, recorded_at"))
public class PricePoint {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "product_id", nullable = false)
	private Long productId;

	@Column(nullable = false)
	private int price;

	@Column(name = "recorded_at", nullable = false)
	private Instant recordedAt;

	protected PricePoint() {
	}

	public PricePoint(Long productId, int price, Instant recordedAt) {
		this.productId = productId;
		this.price = price;
		this.recordedAt = recordedAt;
	}

	public int getPrice() {
		return price;
	}

	public Instant getRecordedAt() {
		return recordedAt;
	}
}
