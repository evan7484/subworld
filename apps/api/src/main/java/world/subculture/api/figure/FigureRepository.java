package world.subculture.api.figure;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import world.subculture.api.catalog.Work;
import world.subculture.api.search.Match;
import world.subculture.api.search.SearchDictionary.Kind;
import world.subculture.api.search.SearchQuery;

public interface FigureRepository extends JpaRepository<Figure, Long>, JpaSpecificationExecutor<Figure> {

	@Override
	@EntityGraph(attributePaths = "work")
	Page<Figure> findAll(Specification<Figure> filter, Pageable pageable);

	/**
	 * 지금 파는 곳이 있는 것만.
	 *
	 * @param doll true면 넨도로이드 돌만, false면 넨도로이드 돌을 뺀 피규어만
	 * @param q null이면 전부
	 */
	default Page<Figure> search(boolean doll, Long workId, SearchQuery q, Pageable pageable) {
		return findAll((f, query, cb) -> {
			List<Predicate> all = new ArrayList<>();
			all.add(cb.greaterThan(f.get("offerCount"), 0));
			all.add(doll ? cb.equal(f.get("kind"), Figure.Kind.NENDOROID_DOLL)
					: cb.or(cb.isNull(f.get("kind")), cb.equal(f.get("kind"), Figure.Kind.FIGURE)));
			if (workId != null) {
				all.add(cb.equal(f.get("work").get("id"), workId));
			}
			if (q != null) {
				all.add(new Match(cb) {

					@Override
					protected List<Expression<String>> names() {
						return List.of(f.get("searchText"));
					}

					@Override
					protected Expression<Long> work() {
						return f.get("work").get("id");
					}

					/** 이 목록은 모두 피규어다. */
					@Override
					protected Predicate kind(Kind kind) {
						return switch (kind) {
							case FIGURE -> cb.conjunction();
							case NENDOROID -> doll ? cb.conjunction() : null;
							case SCALE -> scale();
							default -> null;
						};
					}

					private Predicate scale() {
						return cb.or(List.of("1/4", "1/5", "1/6", "1/7", "1/8")
							.stream()
							.map(size -> cb.like(f.get("searchText"), "%" + size + "%"))
							.toArray(Predicate[]::new));
					}
				}.all(q));
			}
			return cb.and(all.toArray(Predicate[]::new));
		}, pageable);
	}

	@EntityGraph(attributePaths = "work")
	Optional<Figure> findWithWorkById(Long id);

	@EntityGraph(attributePaths = "work")
	List<Figure> findByIdIn(Collection<Long> ids);

	/** 여러 쇼핑몰에서 파는 것: 가격을 견줄 거리가 있는 화면이다. */
	@Query("select f.id from Figure f where f.shopCount >= 2 order by f.id desc")
	List<Long> findComparableIds();

	boolean existsByKindIsNull();

	/** @param into 옮겨 갈 작품. null이면 연결만 끊는다 */
	@Modifying(flushAutomatically = true)
	@Query("update Figure x set x.work = :into where x.work = :from")
	void moveWork(@Param("from") Work from, @Param("into") Work into);
}
