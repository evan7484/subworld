package world.subculture.api.catalog;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WorkRepository extends JpaRepository<Work, Long> {

	Optional<Work> findByNormKey(String normKey);

	/**
	 * @param missingGenre true면 장르를 아직 정하지 않은 것만 (관리자 보정용)
	 * @param guessedGenre true면 장르가 추정값이고 관리자가 아직 확인하지 않은 것만 (관리자 검토용)
	 */
	@Query("""
			select w from Work w
			where w.productCount > 0 and (:q is null or replace(lower(w.title), ' ', '') like :q)
			  and (:genre is null or w.genre = :genre)
			  and (:missingGenre = false or w.genre is null)
			  and (:guessedGenre = false or (w.genre is not null and (w.genreManual is null or w.genreManual = false)))
			""")
	Page<Work> search(@Param("q") String likePattern, @Param("genre") WorkGenre genre,
			@Param("missingGenre") boolean missingGenre, @Param("guessedGenre") boolean guessedGenre,
			Pageable pageable);

	@Modifying
	@Query("update Work w set w.productCount = (select count(p) from Product p where p.work = w)")
	void refreshProductCounts();
}
