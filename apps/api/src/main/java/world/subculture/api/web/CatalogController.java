package world.subculture.api.web;

import java.time.Duration;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import world.subculture.api.catalog.FigureClass;
import world.subculture.api.catalog.PricePointRepository;
import world.subculture.api.catalog.Product;
import world.subculture.api.catalog.ProductFilter;
import world.subculture.api.catalog.ProductRepository;
import world.subculture.api.catalog.ProductType;
import world.subculture.api.catalog.Work;
import world.subculture.api.catalog.WorkCovers;
import world.subculture.api.catalog.WorkGenre;
import world.subculture.api.catalog.WorkRepository;
import world.subculture.api.crawl.CrawlerRegistry;
import world.subculture.api.search.SearchParser;
import world.subculture.api.search.SearchQuery;
import world.subculture.api.search.SearchService;
import world.subculture.api.view.ProductView;
import world.subculture.api.view.ProductViewRepository;
import world.subculture.api.web.Dtos.Facets;
import world.subculture.api.web.Dtos.Option;
import world.subculture.api.web.Dtos.PriceRecord;
import world.subculture.api.web.Dtos.ProductDetail;
import world.subculture.api.web.Dtos.ProductItem;
import world.subculture.api.web.Dtos.ReleaseMonth;
import world.subculture.api.web.Dtos.SourceRef;
import world.subculture.api.web.Dtos.TypeCount;
import world.subculture.api.web.Dtos.WorkDetail;
import world.subculture.api.web.Dtos.WorkRef;
import world.subculture.api.web.Dtos.WorkSummary;

/** 프론트엔드가 쓰는 읽기 전용 카탈로그 API. */
@RestController
@RequestMapping("/api")
@Transactional(readOnly = true)
public class CatalogController {

	private static final int MAX_PAGE_SIZE = 60;

	private final WorkRepository works;

	private final ProductRepository products;

	/** "가격 내린 상품"에 남겨 두는 기간. */
	private static final Duration DROP_WINDOW = Duration.ofDays(30);

	private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

	private final CrawlerRegistry registry;

	private final ProductItems items;

	private final AdminGuard admin;

	private final PricePointRepository pricePoints;

	private final WorkCovers covers;

	private final SearchParser parser;

	private final SearchService search;

	private final ProductViewRepository views;

	public CatalogController(ProductViewRepository views, WorkRepository works, ProductRepository products, CrawlerRegistry registry,
			PricePointRepository pricePoints, ProductItems items, AdminGuard admin, WorkCovers covers, SearchParser parser,
			SearchService search) {
		this.parser = parser;
		this.search = search;
		this.covers = covers;
		this.views = views;
		this.admin = admin;
		this.items = items;
		this.pricePoints = pricePoints;
		this.works = works;
		this.products = products;
		this.registry = registry;
	}

	@GetMapping("/works")
	public PageResponse<WorkSummary> works(@RequestParam(required = false) String q,
			@RequestParam(required = false) WorkGenre genre,
			@RequestParam(defaultValue = "false") boolean missingGenre,
			@RequestParam(defaultValue = "false") boolean guessedGenre,
			@RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "24") int size) {
		PageRequest pageable = PageRequest.of(pageIndex(page), pageSize(size),
				Sort.by(Sort.Order.desc("productCount"), Sort.Order.asc("title")));
		return PageResponse.of(works.search(parser.parse(q), genre, missingGenre, guessedGenre, pageable), WorkSummary::of);
	}

	@GetMapping("/works/{id}")
	public WorkDetail work(@PathVariable Long id) {
		Work work = works.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
		return new WorkDetail(work.getId(), work.getTitle(), work.getImageUrl(), work.getProductCount(),
				work.getGenre(), work.isGenreGuessed(), work.isImageManual(), typeCounts(id));
	}

	@GetMapping("/types")
	public List<TypeCount> types() {
		return typeCounts(null);
	}

	@GetMapping("/products")
	public PageResponse<ProductItem> products(@RequestParam(required = false) Long workId,
			@RequestParam(required = false) ProductType type, @RequestParam(required = false) String source,
			@RequestParam(required = false) String q, @RequestParam(required = false) String releaseMonth,
			@RequestParam(defaultValue = "false") boolean dropped,
			@RequestParam(required = false) Boolean nendoroid, @RequestParam(required = false) Boolean gacha,
			@RequestParam(required = false) WorkGenre genre, @RequestParam(required = false) String maker,
			@RequestParam(required = false) FigureClass figureClass,
			@RequestParam(required = false) Integer minPrice, @RequestParam(required = false) Integer maxPrice,
			@RequestParam(defaultValue = "latest") String sort, @RequestParam(defaultValue = "1") int page,
			@RequestParam(defaultValue = "24") int size) {
		SearchQuery query = parser.parse(q);
		// 검색어가 없으면 관련도라는 것이 없으니 새로 들어온 순으로 보여준다.
		ProductFilter.Order order = sort.equals("popular") ? ProductFilter.Order.POPULAR
				: sort.equals("relevance") && query != null ? ProductFilter.Order.RELEVANCE : ProductFilter.Order.GIVEN;
		PageRequest pageable = PageRequest.of(pageIndex(page), pageSize(size),
				order != ProductFilter.Order.GIVEN ? Sort.unsorted() : productSort(sort.equals("relevance") ? "latest" : sort));
		String month = blankToNull(releaseMonth);
		Instant droppedSince = dropped ? Instant.now().minus(DROP_WINDOW) : null;
		return PageResponse.of(products.findAll(new ProductFilter(workId, type, blankToNull(source), query,
				month != null ? parseMonth(month).toString() : null, droppedSince, nendoroid, gacha, genre,
				blankToNull(maker), figureClass, minPrice, maxPrice, order), pageable), items::of);
	}

	/** @param corrected 결과가 없어 고친 검색어. 이 값으로 다시 찾으면 결과가 있다 */
	public record RelatedSearch(String corrected, List<WorkSummary> works, List<String> terms) {
	}

	/** 검색창 자동완성에 쓸 작품과 캐릭터 이름 전부. 웹이 한 번 받아 두고 쓴다. */
	@GetMapping("/search/names")
	public List<SearchService.Name> names() {
		return search.names();
	}

	/** 검색 화면에 곁들일 관련 작품과 검색어. */
	@GetMapping("/search/related")
	public RelatedSearch related(@RequestParam String q) {
		SearchService.Related related = search.related(q);
		return new RelatedSearch(related.corrected(), related.works().stream().map(WorkSummary::of).toList(),
				related.terms());
	}

	/** 상품 목록 필터의 선택지. 작품이나 종류를 주면 그 안에 상품이 있는 것만 나온다. */
	@GetMapping("/products/facets")
	public Facets facets(@RequestParam(required = false) Long workId,
			@RequestParam(required = false) ProductType type) {
		return new Facets(
				products.countByMaker(workId, type)
					.stream()
					.map(m -> new Option(m.getName(), m.getName(), m.getCount()))
					.toList(),
				products.countBySource(workId, type)
					.stream()
					.map(s -> new Option(s.getName(), registry.displayName(s.getName()), s.getCount()))
					.toList());
	}

	/** 관리자: 작품의 장르를 정한다. genre가 null이면 지운다. */
	@PutMapping("/admin/works/{id}/genre")
	@Transactional
	public WorkSummary editGenre(@RequestHeader(name = "X-Admin-Token", required = false) String token,
			@PathVariable Long id, @RequestBody GenreEdit edit) {
		admin.authorize(token);
		Work work = works.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
		work.editGenre(edit.genre());
		return WorkSummary.of(work);
	}

	public record GenreEdit(WorkGenre genre) {
	}

	/** 관리자: 작품의 대표 사진을 그 작품 상품의 사진으로 정한다. productId가 null이면 다시 자동으로 고른다. */
	@PutMapping("/admin/works/{id}/image")
	@Transactional
	public WorkSummary editImage(@RequestHeader(name = "X-Admin-Token", required = false) String token,
			@PathVariable Long id, @RequestBody ImageEdit edit) {
		admin.authorize(token);
		Work work = works.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
		if (edit.productId() == null) {
			work.releaseImage();
			covers.refresh();
			return WorkSummary.of(work);
		}
		String image = products.findWithWorkById(edit.productId())
			.filter(p -> p.getWork() != null && p.getWork().getId().equals(id))
			.map(Product::getImageUrl)
			.filter(url -> !url.isBlank())
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "productId"));
		work.editImage(image);
		return WorkSummary.of(work);
	}

	public record ImageEdit(Long productId) {
	}

	@GetMapping("/products/{id}")
	public ProductDetail product(@PathVariable Long id) {
		Product product = products.findWithWorkById(id)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
		List<PriceRecord> prices = pricePoints.findByProductIdOrderByRecordedAtAsc(id)
			.stream()
			.map(p -> new PriceRecord(p.getPrice(), p.getRecordedAt()))
			.toList();
		return new ProductDetail(items.of(product), prices, views.findById(id).map(ProductView::getViews).orElse(0L));
	}

	/** 발매 월별 상품 수. {@code from}을 생략하면 이번 달부터. {@code gacha}가 true면 가챠만, false면 가챠를 뺀다. */
	@GetMapping("/releases")
	public List<ReleaseMonth> releases(@RequestParam(required = false) String from,
			@RequestParam(required = false) Boolean gacha) {
		YearMonth start = blankToNull(from) != null ? parseMonth(from) : YearMonth.now(SEOUL);
		return products.countByReleaseMonth(start.toString(), gacha)
			.stream()
			.map(m -> new ReleaseMonth(m.getMonth(), m.getCount()))
			.toList();
	}

	private static YearMonth parseMonth(String month) {
		try {
			return YearMonth.parse(month);
		}
		catch (DateTimeParseException e) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "month: yyyy-MM");
		}
	}

	/** 상품이 없는 종류도 0으로 채워 항상 같은 순서로 돌려준다. */
	private List<TypeCount> typeCounts(Long workId) {
		Map<ProductType, Long> counts = products.countByType(workId)
			.stream()
			.collect(Collectors.toMap(ProductRepository.TypeCount::getType, ProductRepository.TypeCount::getCount));
		return Arrays.stream(ProductType.values())
			.map(t -> new TypeCount(t, t.label(), counts.getOrDefault(t, 0L)))
			.toList();
	}

	private static Sort productSort(String sort) {
		return switch (sort) {
			case "price_asc" -> Sort.by(Sort.Order.asc("price").nullsLast(), Sort.Order.desc("id"));
			case "price_desc" -> Sort.by(Sort.Order.desc("price").nullsLast(), Sort.Order.desc("id"));
			case "latest" -> Sort.by(Sort.Order.desc("firstSeenAt"), Sort.Order.desc("id"));
			case "price_changed" -> Sort.by(Sort.Order.desc("priceChangedAt").nullsLast(), Sort.Order.desc("id"));
			default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"sort: latest|popular|price_asc|price_desc|price_changed");
		};
	}

	private static int pageIndex(int page) {
		return Math.max(page, 1) - 1;
	}

	private static int pageSize(int size) {
		return Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
	}

	private static String blankToNull(String s) {
		return s == null || s.isBlank() ? null : s;
	}
}
