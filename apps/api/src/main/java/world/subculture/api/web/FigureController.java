package world.subculture.api.web;


import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import world.subculture.api.catalog.Product;
import world.subculture.api.catalog.ProductRepository;
import world.subculture.api.catalog.ProductType;
import world.subculture.api.catalog.Work;
import world.subculture.api.figure.Figure;
import world.subculture.api.figure.FigureLinker;
import world.subculture.api.figure.FigureRepository;
import world.subculture.api.figure.FigureTitle;
import world.subculture.api.web.Dtos.ProductItem;
import world.subculture.api.web.Dtos.WorkRef;
import world.subculture.api.search.SearchParser;

/**
 * 피규어 도감: 여러 쇼핑몰의 같은 피규어를 하나로 묶어 보여준다. 번호 있는 넨도로이드는 넨도 도감에 따로 있고,
 * 넨도로이드 돌은 {@code kind=NENDOROID_DOLL}로 따로 본다.
 */
@RestController
@RequestMapping("/api")
public class FigureController {

	private static final int MAX_PAGE_SIZE = 60;

	private static final int MAX_BATCH = 300;

	/**
	 * @param minPrice 지금 파는 곳 중 최저가. 모두 품절이면 품절되기 전의 최저가
	 * @param soldOut 파는 곳이 모두 품절인지
	 * @param offerCount 묶인 상품 수. 0이면 지금 파는 곳이 없다
	 */
	public record FigureItem(Long id, Figure.Kind kind, String name, String imageUrl, WorkRef work, Integer minPrice, int offerCount,
			int shopCount, boolean soldOut) {

		static FigureItem of(Figure f) {
			Work work = f.getWork();
			return new FigureItem(f.getId(), f.getKind(), f.getName(), f.getImageUrl(),
					work != null ? new WorkRef(work.getId(), work.getTitle()) : null, f.getMinPrice(),
					f.getOfferCount(), f.getShopCount(), f.isSoldOut());
		}
	}

	/** @param offers 판매처별 상품, 싼 순. 품절된 것은 뒤에 둔다 */
	public record FigureDetail(FigureItem figure, List<ProductItem> offers) {
	}

	/** @param figureId 옮길 피규어. null이면 이 상품만의 새 피규어로 떼어낸다 */
	public record FigureMove(Long figureId) {
	}

	private final FigureRepository figures;

	private final ProductRepository products;

	private final FigureLinker linker;

	private final ProductItems items;

	private final AdminGuard admin;

	private final SearchParser parser;

	public FigureController(FigureRepository figures, ProductRepository products, FigureLinker linker,
			ProductItems items, AdminGuard admin, SearchParser parser) {
		this.parser = parser;
		this.figures = figures;
		this.products = products;
		this.linker = linker;
		this.items = items;
		this.admin = admin;
	}

	@GetMapping("/figures")
	@Transactional(readOnly = true)
	public PageResponse<FigureItem> list(@RequestParam(required = false) String q,
			@RequestParam(required = false) Long workId, @RequestParam(defaultValue = "FIGURE") Figure.Kind kind,
			@RequestParam(defaultValue = "latest") String sort,
			@RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "24") int size) {
		Sort order = switch (sort) {
			case "price_asc" -> Sort.by(Sort.Order.asc("minPrice").nullsLast(), Sort.Order.desc("id"));
			case "price_desc" -> Sort.by(Sort.Order.desc("minPrice").nullsLast(), Sort.Order.desc("id"));
			case "latest" -> Sort.by(Sort.Order.desc("latestSeenAt"), Sort.Order.desc("id"));
			default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "sort: latest|price_asc|price_desc");
		};
		PageRequest pageable = PageRequest.of(Math.max(page, 1) - 1, Math.min(Math.max(size, 1), MAX_PAGE_SIZE), order);
		return PageResponse.of(figures.search(kind == Figure.Kind.NENDOROID_DOLL, workId, parser.parse(q), pageable), FigureItem::of);
	}

	/** 여러 종을 한 번에. 받은 순서대로 돌려주고, 없는 것은 뺀다. */
	@GetMapping("/figures/batch")
	@Transactional(readOnly = true)
	public List<FigureItem> batch(@RequestParam List<Long> ids) {
		List<Long> keys = ids.stream().distinct().limit(MAX_BATCH).toList();
		Map<Long, Figure> found = figures.findByIdIn(keys).stream().collect(Collectors.toMap(Figure::getId, f -> f));
		return keys.stream().map(found::get).filter(Objects::nonNull).map(FigureItem::of).toList();
	}

	@GetMapping("/figures/{id}")
	@Transactional(readOnly = true)
	public FigureDetail detail(@PathVariable Long id) {
		return toDetail(find(id));
	}

	/** 상품명 규칙을 고친 뒤 크롤링을 기다리지 않고 다시 묶는다. */
	@PostMapping("/admin/figures/relink")
	public FigureLinker.Result relink(@RequestHeader(name = "X-Admin-Token", required = false) String token) {
		admin.authorize(token);
		return linker.relink();
	}

	/** 잘못 묶인 상품을 다른 피규어로 옮기거나 떼어낸다. */
	@PutMapping("/admin/products/{productId}/figure")
	@Transactional
	public FigureDetail move(@RequestHeader(name = "X-Admin-Token", required = false) String token,
			@PathVariable Long productId, @RequestBody FigureMove move) {
		admin.authorize(token);
		Product product = products.findWithWorkById(productId)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
		if (product.getType() != ProductType.FIGURE || product.getNendoroidNumber() != null
				|| (product.getTitle().contains("넨도로이드") && !FigureTitle.isNendoroidDoll(product.getTitle()))) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "피규어 상품이 아님");
		}
		Figure target = move.figureId() == null ? null
				: figures.findById(move.figureId())
					.orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "없는 피규어"));
		return toDetail(linker.move(product, target));
	}

	private Figure find(Long id) {
		return figures.findWithWorkById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
	}

	private FigureDetail toDetail(Figure figure) {
		return new FigureDetail(FigureItem.of(figure),
				products.findByFigureIdOrderByPriceAsc(figure.getId()).stream()
					.sorted(Comparator.comparing(Product::isSoldOut))
					.map(items::of)
					.toList());
	}

}
