package world.subculture.api.catalog;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import world.subculture.api.search.Match;
import world.subculture.api.search.SearchDictionary.Kind;
import world.subculture.api.search.SearchQuery;

/**
 * 상품 목록의 조건. null인 것은 가리지 않는다.
 *
 * @param droppedSince 이 뒤에 값이 내린 것만. 품절된 것은 뺀다
 * @param nendoroid true면 넨도로이드만, false면 넨도로이드를 뺀 것만
 * @param gacha true면 가챠만, false면 가챠를 뺀 것만
 * @param byRelevance 검색어와 가까운 순서로 늘어놓는다. 이때 정렬이 없는 Pageable을 넘긴다
 */
public record ProductFilter(Long workId, ProductType type, String source, SearchQuery q, String releaseMonth,
		Instant droppedSince, Boolean nendoroid, Boolean gacha, WorkGenre genre, String maker, FigureClass figureClass,
		Integer minPrice, Integer maxPrice, boolean byRelevance) implements Specification<Product> {

	@Override
	public Predicate toPredicate(Root<Product> p, CriteriaQuery<?> query, CriteriaBuilder cb) {
		List<Predicate> all = new ArrayList<>();
		if (workId != null) {
			all.add(cb.equal(p.get("work").get("id"), workId));
		}
		if (type != null) {
			all.add(cb.equal(p.get("type"), type));
		}
		if (source != null) {
			all.add(cb.equal(p.get("source"), source));
		}
		if (releaseMonth != null) {
			all.add(cb.equal(p.get("releaseMonth"), releaseMonth));
		}
		if (droppedSince != null) {
			all.add(cb.greaterThanOrEqualTo(p.get("priceChangedAt"), droppedSince));
			all.add(cb.lessThan(p.<Integer>get("price"), p.<Integer>get("previousPrice")));
			all.add(cb.or(cb.isNull(p.get("soldOut")), cb.isFalse(p.get("soldOut"))));
		}
		if (nendoroid != null) {
			Predicate is = isNendoroid(p, cb);
			all.add(nendoroid ? is : cb.not(is));
		}
		if (gacha != null) {
			all.add(gacha ? cb.equal(p.get("type"), ProductType.GACHA) : cb.notEqual(p.get("type"), ProductType.GACHA));
		}
		if (genre != null) {
			all.add(cb.equal(p.get("work").get("genre"), genre));
		}
		if (maker != null) {
			all.add(cb.equal(p.get("maker"), maker));
		}
		if (figureClass != null) {
			all.add(cb.equal(p.get("figureClass"), figureClass));
		}
		if (minPrice != null) {
			all.add(cb.greaterThanOrEqualTo(p.get("price"), minPrice));
		}
		if (maxPrice != null) {
			all.add(cb.lessThanOrEqualTo(p.get("price"), maxPrice));
		}
		if (q != null) {
			Match match = match(p, cb);
			all.add(match.all(q));
			if (byRelevance && query != null && query.getResultType() == Product.class) {
				query.orderBy(cb.asc(match.rank(q)), cb.desc(p.get("firstSeenAt")), cb.desc(p.get("id")));
			}
		}
		return cb.and(all.toArray(Predicate[]::new));
	}

	private static Predicate isNendoroid(Root<Product> p, CriteriaBuilder cb) {
		return cb.or(cb.isNotNull(p.get("nendoroidNumber")), cb.like(p.get("title"), "%넨도로이드%"));
	}

	private static Match match(Root<Product> p, CriteriaBuilder cb) {
		return new Match(cb) {

			@Override
			protected List<Expression<String>> names() {
				return List.of(p.get("title"));
			}

			@Override
			protected Expression<Long> work() {
				return p.get("work").get("id");
			}

			@Override
			protected Predicate kind(Kind kind) {
				return switch (kind) {
					case FIGURE, GOODS, GACHA, CD, LP, BLURAY, BOOK ->
						cb.equal(p.get("type"), ProductType.valueOf(kind.name()));
					case SCALE, PRIZE -> cb.equal(p.get("figureClass"), FigureClass.valueOf(kind.name()));
					case NENDOROID -> cb.isNotNull(p.get("nendoroidNumber"));
					case PREORDER -> cb.isTrue(p.get("preorder"));
				};
			}
		};
	}
}
