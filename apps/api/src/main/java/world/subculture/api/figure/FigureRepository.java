package world.subculture.api.figure;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FigureRepository extends JpaRepository<Figure, Long> {

	/**
	 * 지금 파는 곳이 있는 것만.
	 *
	 * @param doll true면 넨도로이드 돌만, false면 넨도로이드 돌을 뺀 피규어만
	 */
	@EntityGraph(attributePaths = "work")
	@Query("""
			select f from Figure f
			where f.offerCount > 0
			  and ((:doll = true and f.kind = world.subculture.api.figure.Figure.Kind.NENDOROID_DOLL)
			       or (:doll = false and (f.kind is null or f.kind = world.subculture.api.figure.Figure.Kind.FIGURE)))
			  and (:workId is null or f.work.id = :workId)
			  and (:q is null or f.searchText like :q)
			""")
	Page<Figure> search(@Param("doll") boolean doll, @Param("workId") Long workId, @Param("q") String likePattern, Pageable pageable);

	@EntityGraph(attributePaths = "work")
	Optional<Figure> findWithWorkById(Long id);

	boolean existsByKindIsNull();

}
