package world.subculture.api.nendoroid;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import world.subculture.api.catalog.TextKeys;
import world.subculture.api.catalog.Work;

public interface NendoroidRepository extends JpaRepository<Nendoroid, Long> {

	@EntityGraph(attributePaths = "work")
	Optional<Nendoroid> findByNumber(String number);

	/**
	 * @param q {@link TextKeys#likePattern} 결과. 번호·한글·일본어 이름과 작품명에서 찾는다
	 * @param missingKo true면 한글 이름이 아직 없는 것만 (관리자 보정용)
	 * @param guessedKo true면 한글이 번역한 값이고 관리자가 아직 확인하지 않은 것만 (관리자 검토용)
	 * @param gender 이 성별인 것만. null이면 가리지 않는다
	 * @param missingGender true면 성별을 아직 적지 않은 것만 (관리자 보정용)
	 * @param guessedGender true면 성별이 추정값이고 관리자가 아직 확인하지 않은 것만 (관리자 검토용)
	 */
	@EntityGraph(attributePaths = "work")
	@Query("""
			select n from Nendoroid n
			where (:workId is null or n.work.id = :workId)
			  and (:missingKo = false or n.nameKo is null)
			  and (:guessedKo = false or (n.koManual = false and (n.nameKoGuessed = true or n.seriesKoGuessed = true)))
			  and (:gender is null or n.gender = :gender)
			  and (:missingGender = false or n.gender is null)
			  and (:guessedGender = false or (n.gender is not null and (n.genderManual is null or n.genderManual = false)))
			  and (:q is null or replace(lower(n.number), ' ', '') like :q or replace(lower(n.nameKo), ' ', '') like :q or replace(lower(n.seriesKo), ' ', '') like :q
			       or replace(lower(n.nameJa), ' ', '') like :q or replace(lower(n.seriesJa), ' ', '') like :q)
			""")
	Page<Nendoroid> search(@Param("q") String likePattern, @Param("workId") Long workId,
			@Param("missingKo") boolean missingKo, @Param("guessedKo") boolean guessedKo, @Param("gender") Nendoroid.Gender gender,
			@Param("missingGender") boolean missingGender, @Param("guessedGender") boolean guessedGender,
			Pageable pageable);

	@EntityGraph(attributePaths = "work")
	List<Nendoroid> findByNumberIn(Collection<String> numbers);

	long countByNameKoIsNotNull();

	/** 작품(한글이 없으면 일본어 작품명)에 속한 넨도로이드 수. 수집률의 분모다. */
	@Query("select count(n) from Nendoroid n where coalesce(n.seriesKo, n.seriesJa) = :series")
	long countBySeries(@Param("series") String series);

	interface SeriesTotal {

		String getSeries();

		long getTotal();

	}

	/** 작품별 넨도로이드 수 전체. 브라우저에만 있는 기록의 수집률을 계산할 때 쓴다. */
	@Query("""
			select coalesce(n.seriesKo, n.seriesJa) as series, count(n) as total from Nendoroid n
			where coalesce(n.seriesKo, n.seriesJa) is not null
			group by coalesce(n.seriesKo, n.seriesJa)
			""")
	java.util.List<SeriesTotal> seriesTotals();

	List<Nendoroid> findByWork(Work work);
}
