package world.subculture.api.view;

import java.time.Duration;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** 상품 하나의 조회수. 인기순 정렬에만 쓰고 화면에는 보이지 않는다. 공개 서버에만 쌓인다. 상품 표에 두면 수집한 것을 보낼 때마다 덮어써진다. 누가 봤는지는 저장하지 않는다. */
@Entity
@Table(name = "product_view")
public class ProductView {

	/** 이만큼 지나면 조회 한 번의 무게가 절반이 된다. */
	private static final Duration HALF_LIFE = Duration.ofDays(14);

	@Id
	@Column(name = "product_id")
	private Long productId;

	@Column(nullable = false)
	private long views;

	/**
	 * 인기순의 기준. 최근의 조회일수록 무겁게 더한 값의 로그다. 로그로 두면 시간이 흘러도 순서가 그대로라, 다시 계산하지 않고 견줄 수
	 * 있다.
	 */
	@Column(nullable = false)
	private double heat;

	protected ProductView() {
	}

	public ProductView(Long productId) {
		this.productId = productId;
		this.heat = Double.NEGATIVE_INFINITY;
	}

	public void add(Instant now) {
		double weight = (double) now.getEpochSecond() / HALF_LIFE.toSeconds();
		double larger = Math.max(heat, weight);
		// log2(2^heat + 2^weight). 그대로 거듭제곱하면 너무 커진다.
		heat = views == 0 ? weight
				: larger + Math.log1p(Math.pow(2, Math.min(heat, weight) - larger)) / Math.log(2);
		views++;
	}

	public long getViews() {
		return views;
	}

	public double getHeat() {
		return heat;
	}
}
