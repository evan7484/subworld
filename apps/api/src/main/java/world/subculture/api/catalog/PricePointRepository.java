package world.subculture.api.catalog;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface PricePointRepository extends JpaRepository<PricePoint, Long> {

	List<PricePoint> findByProductIdOrderByRecordedAtAsc(Long productId);

	void deleteByProductId(Long productId);

	/** 가격 기록이 하나도 없는 상품에 마지막으로 확인한 가격을 첫 기록으로 넣는다. */
	@Modifying
	@Query(value = """
			insert into price_point (product_id, price, recorded_at)
			select p.id, p.price, p.last_seen_at from product p
			where p.price is not null and not exists (select 1 from price_point pp where pp.product_id = p.id)
			""", nativeQuery = true)
	int seedMissing();
}
