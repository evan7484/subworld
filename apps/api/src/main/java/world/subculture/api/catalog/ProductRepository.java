package world.subculture.api.catalog;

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
			""")
	Page<Product> search(@Param("workId") Long workId, @Param("type") ProductType type,
			@Param("source") String source, @Param("q") String likePattern, Pageable pageable);

	@Query("select p.type as type, count(p) as count from Product p where (:workId is null or p.work.id = :workId) group by p.type")
	List<TypeCount> countByType(@Param("workId") Long workId);

	List<Product> findByWorkIsNull();

	interface TypeCount {
		ProductType getType();

		long getCount();
	}
}
