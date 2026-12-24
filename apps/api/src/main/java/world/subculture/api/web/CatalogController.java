package world.subculture.api.web;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import world.subculture.api.catalog.Product;
import world.subculture.api.catalog.ProductRepository;
import world.subculture.api.catalog.ProductType;
import world.subculture.api.catalog.Work;
import world.subculture.api.catalog.WorkRepository;
import world.subculture.api.crawl.CrawlerRegistry;
import world.subculture.api.web.Dtos.ProductItem;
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

	private final CrawlerRegistry registry;

	public CatalogController(WorkRepository works, ProductRepository products, CrawlerRegistry registry) {
		this.works = works;
		this.products = products;
		this.registry = registry;
	}

	@GetMapping("/works")
	public PageResponse<WorkSummary> works(@RequestParam(required = false) String q,
			@RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "24") int size) {
		PageRequest pageable = PageRequest.of(pageIndex(page), pageSize(size),
				Sort.by(Sort.Order.desc("productCount"), Sort.Order.asc("title")));
		return PageResponse.of(works.search(likePattern(q), pageable), WorkSummary::of);
	}

	@GetMapping("/works/{id}")
	public WorkDetail work(@PathVariable Long id) {
		Work work = works.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
		return new WorkDetail(work.getId(), work.getTitle(), work.getImageUrl(), work.getProductCount(),
				typeCounts(id));
	}

	@GetMapping("/types")
	public List<TypeCount> types() {
		return typeCounts(null);
	}

	@GetMapping("/products")
	public PageResponse<ProductItem> products(@RequestParam(required = false) Long workId,
			@RequestParam(required = false) ProductType type, @RequestParam(required = false) String source,
			@RequestParam(required = false) String q, @RequestParam(defaultValue = "latest") String sort,
			@RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "24") int size) {
		PageRequest pageable = PageRequest.of(pageIndex(page), pageSize(size), productSort(sort));
		return PageResponse.of(products.search(workId, type, blankToNull(source), likePattern(q), pageable),
				this::toItem);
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

	private ProductItem toItem(Product p) {
		Work work = p.getWork();
		return new ProductItem(p.getId(), p.getTitle(), p.getType(), p.getType().label(), p.getSubCategory(),
				p.getPrice(), p.getImageUrl(), p.getProductUrl(),
				new SourceRef(p.getSource(), p.getSeller() != null ? p.getSeller() : registry.displayName(p.getSource())),
				work != null ? new WorkRef(work.getId(), work.getTitle()) : null, p.getFirstSeenAt());
	}

	private static Sort productSort(String sort) {
		return switch (sort) {
			case "price_asc" -> Sort.by(Sort.Order.asc("price").nullsLast(), Sort.Order.desc("id"));
			case "price_desc" -> Sort.by(Sort.Order.desc("price").nullsLast(), Sort.Order.desc("id"));
			case "latest" -> Sort.by(Sort.Order.desc("firstSeenAt"), Sort.Order.desc("id"));
			default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "sort: latest|price_asc|price_desc");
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

	/** LIKE 와일드카드 문자를 이스케이프하지 않고 제거한다: 검색어에 %나 _가 필요한 경우가 없다. */
	private static String likePattern(String q) {
		if (q == null) {
			return null;
		}
		String cleaned = q.replace("%", " ").replace("_", " ").strip().toLowerCase(Locale.ROOT);
		return cleaned.isEmpty() ? null : "%" + cleaned + "%";
	}
}
