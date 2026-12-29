package world.subculture.api.catalog;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import world.subculture.api.search.Match;
import world.subculture.api.search.SearchDictionary.Kind;
import world.subculture.api.search.SearchQuery;

public interface WorkRepository extends JpaRepository<Work, Long>, JpaSpecificationExecutor<Work> {

	Optional<Work> findByNormKey(String normKey);

	/**
	 * 상품이 있는 작품만.
	 *
	 * @param q null이면 전부
	 * @param missingGenre true면 장르를 아직 정하지 않은 것만 (관리자 보정용)
	 * @param guessedGenre true면 장르가 추정값이고 관리자가 아직 확인하지 않은 것만 (관리자 검토용)
	 */
	default Page<Work> search(SearchQuery q, WorkGenre genre, boolean missingGenre, boolean guessedGenre,
			Pageable pageable) {
		return findAll((w, query, cb) -> {
			List<Predicate> all = new ArrayList<>();
			all.add(cb.greaterThan(w.get("productCount"), 0));
			if (genre != null) {
				all.add(cb.equal(w.get("genre"), genre));
			}
			if (missingGenre) {
				all.add(cb.isNull(w.get("genre")));
			}
			if (guessedGenre) {
				all.add(cb.isNotNull(w.get("genre")));
				all.add(cb.or(cb.isNull(w.get("genreManual")), cb.isFalse(w.get("genreManual"))));
			}
			if (q != null) {
				all.add(new Match(cb) {

					@Override
					protected List<Expression<String>> names() {
						return List.of(w.get("title"));
					}

					@Override
					protected Expression<Long> work() {
						return w.get("id");
					}

					@Override
					protected Predicate kind(Kind kind) {
						return null;
					}
				}.all(q));
			}
			return cb.and(all.toArray(Predicate[]::new));
		}, pageable);
	}

	@Query("select w.id from Work w where w.productCount > 0 order by w.productCount desc")
	List<Long> findListedIds();

	@Modifying
	@Query("update Work w set w.productCount = (select count(p) from Product p where p.work = w)")
	void refreshProductCounts();
}
