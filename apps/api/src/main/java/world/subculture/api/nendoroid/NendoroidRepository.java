package world.subculture.api.nendoroid;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import world.subculture.api.catalog.Work;
import world.subculture.api.search.Match;
import world.subculture.api.search.SearchDictionary.Kind;
import world.subculture.api.search.SearchQuery;

public interface NendoroidRepository extends JpaRepository<Nendoroid, Long>, JpaSpecificationExecutor<Nendoroid> {

	@EntityGraph(attributePaths = "work")
	Optional<Nendoroid> findByNumber(String number);

	@Override
	@EntityGraph(attributePaths = "work")
	Page<Nendoroid> findAll(Specification<Nendoroid> filter, Pageable pageable);

	/**
	 * @param q 번호·한글·일본어 이름과 작품명에서 찾는다. null이면 전부
	 * @param missingKo true면 한글 이름이 아직 없는 것만 (관리자 보정용)
	 * @param guessedKo true면 한글이 번역한 값이고 관리자가 아직 확인하지 않은 것만 (관리자 검토용)
	 * @param gender 이 성별인 것만. null이면 가리지 않는다
	 * @param missingGender true면 성별을 아직 적지 않은 것만 (관리자 보정용)
	 * @param guessedGender true면 성별이 추정값이고 관리자가 아직 확인하지 않은 것만 (관리자 검토용)
	 */
	default Page<Nendoroid> search(SearchQuery q, Long workId, boolean missingKo, boolean guessedKo,
			Nendoroid.Gender gender, boolean missingGender, boolean guessedGender, Pageable pageable) {
		return findAll((n, query, cb) -> {
			List<Predicate> all = new ArrayList<>();
			if (workId != null) {
				all.add(cb.equal(n.get("work").get("id"), workId));
			}
			if (missingKo) {
				all.add(cb.isNull(n.get("nameKo")));
			}
			if (guessedKo) {
				all.add(cb.isFalse(n.get("koManual")));
				all.add(cb.or(cb.isTrue(n.get("nameKoGuessed")), cb.isTrue(n.get("seriesKoGuessed"))));
			}
			if (gender != null) {
				all.add(cb.equal(n.get("gender"), gender));
			}
			if (missingGender) {
				all.add(cb.isNull(n.get("gender")));
			}
			if (guessedGender) {
				all.add(cb.isNotNull(n.get("gender")));
				all.add(cb.or(cb.isNull(n.get("genderManual")), cb.isFalse(n.get("genderManual"))));
			}
			if (q != null) {
				all.add(new Match(cb) {

					@Override
					protected List<Expression<String>> names() {
						return Stream.of("number", "nameKo", "seriesKo", "nameJa", "seriesJa")
							.map(column -> (Expression<String>) n.<String>get(column))
							.toList();
					}

					@Override
					protected Expression<Long> work() {
						return n.get("work").get("id");
					}

					/** 이 목록은 모두 넨도로이드다. */
					@Override
					protected Predicate kind(Kind kind) {
						return kind == Kind.NENDOROID || kind == Kind.FIGURE ? cb.conjunction() : null;
					}
				}.all(q));
			}
			return cb.and(all.toArray(Predicate[]::new));
		}, pageable);
	}

	/** 관리자가 확인했거나 쇼핑몰에서 온 이름과 번역한 이름 모두. */
	@Query("select n.nameKo from Nendoroid n where n.nameKo is not null order by n.numberValue")
	List<String> findKoreanNames();

	@Query("select n.number from Nendoroid n order by n.numberValue desc, n.number")
	List<String> findAllNumbers();

	interface CharacterRow {

		String getName();

		Long getWorkId();

	}

	/** 작품에 이어진 넨도로이드의 한글 이름 전부. */
	@Query("select n.nameKo as name, n.work.id as workId from Nendoroid n where n.nameKo is not null and n.work is not null order by n.numberValue desc")
	List<CharacterRow> findCharacterRows();

	@Query("select n.nameKo from Nendoroid n where n.nameKo is not null and n.work.id = :workId order by n.numberValue desc")
	List<String> findKoreanNamesByWork(@Param("workId") Long workId);

	@EntityGraph(attributePaths = "work")
	List<Nendoroid> findByNumberIn(Collection<String> numbers);

	/** 공식 상품 번호로. 두 종이 한 상품인 세트는 둘 다 나온다. */
	@EntityGraph(attributePaths = "work")
	List<Nendoroid> findBySiteAndProductIdOrderByNumberValue(Nendoroid.Site site, long productId);

	@EntityGraph(attributePaths = "work")
	List<Nendoroid> findByNameJa(String nameJa);

	@Query("select n from Nendoroid n left join fetch n.work")
	List<Nendoroid> findAllWithWork();

	/** 이 달 이후에 발매가 예정된 것. */
	List<Nendoroid> findByUpcomingMonthGreaterThanEqual(String month);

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
