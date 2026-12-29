package world.subculture.api.search;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import world.subculture.api.search.SearchDictionary.Kind;
import world.subculture.api.search.SearchQuery.Token;

/** {@link SearchQuery}를 JPA 조건으로 바꾼다. 목록마다 비교할 이름 컬럼과 종류의 뜻만 다르다. */
public abstract class Match {

	protected final CriteriaBuilder cb;

	protected Match(CriteriaBuilder cb) {
		this.cb = cb;
	}

	/** 비교할 이름 컬럼들. */
	protected abstract List<Expression<String>> names();

	/** 작품 ID. */
	protected abstract Expression<Long> work();

	/** @return 이 목록에서 그 종류를 뜻하는 조건. 이 목록에서 의미가 없으면 null */
	protected abstract Predicate kind(Kind kind);

	/** 통째로 맞거나, 검색어 전체가 작품 이름이거나, 모든 낱말이 맞는 것. */
	public Predicate all(SearchQuery query) {
		List<Predicate> any = new ArrayList<>();
		inWorks(query.wholeWorks(), any);
		any.add(cb.and(query.tokens().stream().map(this::token).toArray(Predicate[]::new)));
		if (query.tokens().size() > 1) {
			any.add(contains(query.whole()));
		}
		return cb.or(any.toArray(Predicate[]::new));
	}

	/**
	 * 관련도: 이름에 검색어가 그대로 있으면 0, 검색어가 가리키는 작품이거나 낱말이 모두 이름에 있으면 1, 나머지는 2. 작품을 가리키는
	 * 검색어면 다른 작품 이름에 우연히 든 것("이블아이"의 "블아")은 뒤로 보낸다.
	 */
	public Expression<Integer> rank(SearchQuery query) {
		boolean namesWork = !query.wholeWorks().isEmpty();
		Predicate exact = contains(query.whole());
		var rank = cb.<Integer>selectCase()
			.when(namesWork ? cb.and(exact, work().in(query.wholeWorks())) : exact, 0);
		if (namesWork) {
			rank = rank.when(work().in(query.wholeWorks()), 1);
		}
		else if (query.tokens().size() > 1) {
			rank = rank.when(cb.and(query.tokens().stream().map(t -> anyText(t.texts())).toArray(Predicate[]::new)), 1);
		}
		return rank.otherwise(2);
	}

	private Predicate token(Token token) {
		List<Predicate> any = new ArrayList<>();
		inWorks(token.works(), any);
		for (Kind kind : token.kinds()) {
			Predicate predicate = kind(kind);
			if (predicate != null) {
				any.add(predicate);
			}
		}
		any.add(anyText(token.texts()));
		return cb.or(any.toArray(Predicate[]::new));
	}

	private void inWorks(Set<Long> ids, List<Predicate> into) {
		if (!ids.isEmpty()) {
			into.add(work().in(ids));
		}
	}

	private Predicate anyText(List<String> texts) {
		return cb.or(texts.stream().map(this::contains).toArray(Predicate[]::new));
	}

	private Predicate contains(String text) {
		// 두 글자는 띄어쓰기를 살려 본다. 없애면 "더블 아크릴"이 "블아"로 읽힌다.
		boolean spaced = text.length() <= 2;
		return cb.or(names().stream()
			.map(name -> cb.like(spaced ? cb.lower(name) : compact(name), "%" + text + "%"))
			.toArray(Predicate[]::new));
	}

	/** 띄어쓰기와 대소문자를 무시하고 비교할 표현식. */
	private Expression<String> compact(Expression<String> column) {
		return cb.function("replace", String.class, cb.lower(column), cb.literal(" "), cb.literal(""));
	}
}
