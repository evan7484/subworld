package world.subculture.api.catalog;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

	Optional<Product> findBySourceAndExternalId(String source, String externalId);

	/** {@link ProductFilter}로 찾는다. */
	@Override
	@EntityGraph(attributePaths = "work")
	Page<Product> findAll(Specification<Product> filter, Pageable pageable);

	/** 작품의 상품을 종류와 피규어 분류로 센 것, 많은 순. */
	@Query("""
			select p.type as type, p.figureClass as figureClass, count(p) as count from Product p
			where p.work.id = :workId group by p.type, p.figureClass order by count(p) desc
			""")
	List<KindCount> countKinds(@Param("workId") Long workId);

	interface KindCount {

		ProductType getType();

		FigureClass getFigureClass();

		long getCount();

	}

	/** 도감 한 종을 파는 상품들을 요약한 것. */
	interface OfferSummary {

		/** 넨도로이드 번호 또는 피규어 ID */
		String getItem();

		/** 살 수 있는 곳의 최저가. 모두 품절이면 null */
		Integer getPrice();

		/** 품절된 곳까지 친 최저가 */
		Integer getLowest();

		/** 품절이 아닌 상품 수. 모르는 것은 품절이 아닌 것으로 친다 */
		long getOpen();

		/** 상품명에 적힌, month 이후의 가장 이른 발매 월 */
		String getReleaseMonth();

	}

	/** 상품명에 이 달 이후의 발매 월이 적힌 넨도로이드의 번호. */
	@Query("select distinct p.nendoroidNumber from Product p where p.nendoroidNumber is not null and p.releaseMonth >= :month")
	List<String> findUpcomingNendoroidNumbers(@Param("month") String month);

	@Query("""
			select p.nendoroidNumber as item, min(case when p.soldOut = true then null else p.price end) as price,
			       min(p.price) as lowest, sum(case when p.soldOut = true then 0 else 1 end) as open,
			       min(case when p.releaseMonth >= :month then p.releaseMonth end) as releaseMonth from Product p
			where p.nendoroidNumber in :numbers group by p.nendoroidNumber
			""")
	List<OfferSummary> summarizeNendoroids(@Param("numbers") Collection<String> numbers, @Param("month") String month);

	@Query("""
			select cast(p.figure.id as string) as item, min(case when p.soldOut = true then null else p.price end) as price,
			       min(p.price) as lowest, sum(case when p.soldOut = true then 0 else 1 end) as open,
			       min(case when p.releaseMonth >= :month then p.releaseMonth end) as releaseMonth from Product p
			where p.figure.id in :ids group by p.figure.id
			""")
	List<OfferSummary> summarizeFigures(@Param("ids") Collection<Long> ids, @Param("month") String month);

	interface Seen {

		String getExternalId();

		Instant getLastSeenAt();

	}

	@Query("select p.externalId as externalId, p.lastSeenAt as lastSeenAt from Product p where p.source = :source")
	List<Seen> findSeen(@Param("source") String source);

	/** 상품 번호 → 마지막으로 본 때 */
	default Map<String, Instant> lastSeenBySource(String source) {
		return findSeen(source).stream().collect(Collectors.toMap(Seen::getExternalId, Seen::getLastSeenAt));
	}

	interface NameCount {

		String getName();

		long getCount();

	}

	/** 제조사별 상품 수, 많은 순. 필터의 선택지다. */
	@Query("""
			select p.maker as name, count(p) as count from Product p
			where p.maker is not null and (:workId is null or p.work.id = :workId) and (:type is null or p.type = :type)
			group by p.maker order by count(p) desc, p.maker
			""")
	List<NameCount> countByMaker(@Param("workId") Long workId, @Param("type") ProductType type);

	/** 쇼핑몰별 상품 수, 많은 순. */
	@Query("""
			select p.source as name, count(p) as count from Product p
			where (:workId is null or p.work.id = :workId) and (:type is null or p.type = :type)
			group by p.source order by count(p) desc, p.source
			""")
	List<NameCount> countBySource(@Param("workId") Long workId, @Param("type") ProductType type);

	@EntityGraph(attributePaths = "work")
	Optional<Product> findWithWorkById(Long id);

	@Query("""
			select p.releaseMonth as month, count(p) as count from Product p
			where p.releaseMonth >= :from
			  and (:gacha is null
			       or (:gacha = true and p.type = world.subculture.api.catalog.ProductType.GACHA)
			       or (:gacha = false and p.type <> world.subculture.api.catalog.ProductType.GACHA))
			group by p.releaseMonth order by p.releaseMonth
			""")
	List<MonthCount> countByReleaseMonth(@Param("from") String fromMonth, @Param("gacha") Boolean gacha);

	interface MonthCount {
		String getMonth();

		long getCount();
	}

	@Query("select p.type as type, count(p) as count from Product p where (:workId is null or p.work.id = :workId) group by p.type")
	List<TypeCount> countByType(@Param("workId") Long workId);

	/**
	 * 피규어 묶음의 대상: 번호 있는 넨도로이드를 뺀 피규어 상품. 넨도로이드 돌은 번호가 없어 넨도 도감에 못
	 * 들어가므로 여기에 넣는다. 그 밖의 번호 없는 넨도로이드 상품(부품 등)은 뺀다.
	 */
	@EntityGraph(attributePaths = "work")
	@Query("""
			select p from Product p
			where p.type = world.subculture.api.catalog.ProductType.FIGURE
			  and p.nendoroidNumber is null
			  and (p.title not like '%넨도로이드%' or p.title like '%넨도로이드 돌%' or p.title like '%넨도로이드돌%')
			""")
	List<Product> findFigureProducts();

	@EntityGraph(attributePaths = "work")
	List<Product> findByFigureIsNotNull();

	@EntityGraph(attributePaths = "work")
	List<Product> findByFigureIdOrderByPriceAsc(Long figureId);

	List<Product> findByWorkIsNull();

	@EntityGraph(attributePaths = "work")
	List<Product> findByTitleContaining(String text);

	List<Product> findByNendoroidNumberOrderByPriceAsc(String nendoroidNumber);

	/** 발매 정보를 읽기 전에 수집된 상품. */
	List<Product> findByPreorderIsNull();

	/** 작품 대표 사진의 후보: 작품이 있고 사진이 있는 피규어. */
	@Query("""
			select p.id as id, p.work.id as workId, p.nendoroidNumber as nendoroidNumber,
			       p.figureClass as figureClass, p.imageUrl as imageUrl
			from Product p
			where p.type = world.subculture.api.catalog.ProductType.FIGURE and p.work is not null
			  and p.imageUrl is not null and p.imageUrl <> ''
			""")
	List<CoverCandidate> findCoverCandidates();

	interface CoverCandidate {

		Long getId();

		Long getWorkId();

		String getNendoroidNumber();

		FigureClass getFigureClass();

		String getImageUrl();

	}

	interface TypeCount {
		ProductType getType();

		long getCount();
	}

	/** @param into 옮겨 갈 작품. null이면 연결만 끊는다 */
	@Modifying(flushAutomatically = true)
	@Query("update Product x set x.work = :into where x.work = :from")
	void moveWork(@Param("from") Work from, @Param("into") Work into);
}
