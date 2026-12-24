package world.subculture.api.catalog;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {

	Optional<Product> findBySourceAndExternalId(String source, String externalId);

	@EntityGraph(attributePaths = "work")
	@Query("""
			select p from Product p
			where (:workId is null or p.work.id = :workId)
			  and (:type is null or p.type = :type)
			  and (:source is null or p.source = :source)
			  and (:q is null or lower(p.title) like :q)
			  and (:releaseMonth is null or p.releaseMonth = :releaseMonth)
			  and (:droppedSince is null or (p.priceChangedAt >= :droppedSince and p.price < p.previousPrice))
			""")
	Page<Product> search(@Param("workId") Long workId, @Param("type") ProductType type,
			@Param("source") String source, @Param("q") String likePattern,
			@Param("releaseMonth") String releaseMonth, @Param("droppedSince") Instant droppedSince,
			Pageable pageable);

	@EntityGraph(attributePaths = "work")
	Optional<Product> findWithWorkById(Long id);

	@Query("""
			select p.releaseMonth as month, count(p) as count from Product p
			where p.releaseMonth >= :from group by p.releaseMonth order by p.releaseMonth
			""")
	List<MonthCount> countByReleaseMonth(@Param("from") String fromMonth);

	interface MonthCount {
		String getMonth();

		long getCount();
	}

	@Query("select p.type as type, count(p) as count from Product p where (:workId is null or p.work.id = :workId) group by p.type")
	List<TypeCount> countByType(@Param("workId") Long workId);

	List<Product> findByWorkIsNull();

	@EntityGraph(attributePaths = "work")
	List<Product> findByTitleContaining(String text);

	List<Product> findByNendoroidNumberOrderByPriceAsc(String nendoroidNumber);

	/** 발매 정보를 읽기 전에 수집된 상품. */
	List<Product> findByPreorderIsNull();

	interface TypeCount {
		ProductType getType();

		long getCount();
	}
}
