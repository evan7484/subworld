package world.subculture.api.web;


import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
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
import world.subculture.api.catalog.TextKeys;
import world.subculture.api.catalog.Work;
import world.subculture.api.catalog.WorkRepository;
import world.subculture.api.crawl.CrawlerRegistry;
import world.subculture.api.nendoroid.NameMatcher;
import world.subculture.api.nendoroid.Nendoroid;
import world.subculture.api.nendoroid.NendoroidLinker;
import world.subculture.api.nendoroid.NendoroidRepository;
import world.subculture.api.nendoroid.NendoroidSyncService;
import world.subculture.api.web.Dtos.SourceRef;
import world.subculture.api.web.Dtos.WorkRef;
import world.subculture.api.search.SearchParser;

/** 넨도로이드 도감 API. 읽기는 공개, 수집 실행과 한글 정보 수정은 관리자 토큰이 필요하다. */
@RestController
@RequestMapping("/api")
public class NendoroidController {

	private static final int MAX_PAGE_SIZE = 60;

	private static final int MAX_BATCH = 300;

	private final NendoroidRepository nendoroids;

	private final ProductRepository products;

	private final WorkRepository works;

	private final CrawlerRegistry registry;

	private final NendoroidSyncService sync;

	private final NendoroidLinker linker;

	private final AdminGuard admin;

	private final SearchParser parser;

	private final NameMatcher matcher;

	public NendoroidController(NendoroidRepository nendoroids, ProductRepository products, WorkRepository works,
			CrawlerRegistry registry, NendoroidSyncService sync, NendoroidLinker linker, AdminGuard admin, SearchParser parser,
			NameMatcher matcher) {
		this.matcher = matcher;
		this.parser = parser;
		this.nendoroids = nendoroids;
		this.products = products;
		this.works = works;
		this.registry = registry;
		this.sync = sync;
		this.linker = linker;
		this.admin = admin;
	}

	/**
	 * @param name 한글 이름이 있으면 한글, 없으면 일본어
	 * @param koGuessed 한글 이름이나 작품명이 번역한 값이고 관리자가 아직 확인하지 않았는지
	 * @param upcomingMonth 이번 달 이후의 발매(재판 포함) 예정 월. 없으면 null
	 * @param gender 캐릭터 성별. 아직 적지 않았으면 null
	 * @param genderGuessed 성별이 이름으로 추정한 값이고 관리자가 아직 확인하지 않았는지
	 */
	public record NendoroidItem(String number, String name, String nameKo, String nameJa, String series,
			WorkRef work, String imageUrl, Integer priceYen, String releaseMonth, String upcomingMonth,
			Nendoroid.Gender gender,
			boolean genderGuessed, boolean koGuessed) {

		public static NendoroidItem of(Nendoroid n) {
			Work work = n.getWork();
			return new NendoroidItem(n.getNumber(), n.getNameKo() != null ? n.getNameKo() : n.getNameJa(),
					n.getNameKo(), n.getNameJa(), n.getSeriesKo() != null ? n.getSeriesKo() : n.getSeriesJa(),
					work != null ? new WorkRef(work.getId(), work.getTitle()) : null, n.getImageUrl(),
					n.getPriceYen(), n.getReleaseMonth(), n.getUpcomingMonth(), n.getGender(), n.isGenderGuessed(),
					n.isKoGuessed());
		}
	}

	/** 이 넨도로이드를 지금 파는 국내 쇼핑몰 상품. */
	public record Offer(Long productId, String title, Integer price, String productUrl, SourceRef source,
			boolean preorder, boolean soldOut) {
	}

	public record NendoroidDetail(NendoroidItem nendoroid, String seriesJa, String seriesKo, boolean koManual,
			String rerelease, String sculptor, String officialUrl, List<Offer> offers) {
	}

	public record KoreanEdit(String nameKo, String seriesKo, Long workId) {
	}

	/** @param gender MALE, FEMALE, OTHER. null이면 적어 둔 성별을 지운다 */
	public record GenderEdit(Nendoroid.Gender gender) {
	}

	public record SeriesCount(String series, long total) {
	}

	/** 작품별 넨도로이드 수. */
	@GetMapping("/nendoroids/series")
	@Transactional(readOnly = true)
	public List<SeriesCount> series() {
		return nendoroids.seriesTotals().stream().map(s -> new SeriesCount(s.getSeries(), s.getTotal())).toList();
	}

	@GetMapping("/nendoroids")
	@Transactional(readOnly = true)
	public PageResponse<NendoroidItem> list(@RequestParam(required = false) String q,
			@RequestParam(required = false) Long workId, @RequestParam(defaultValue = "false") boolean missingKo,
			@RequestParam(defaultValue = "false") boolean guessedKo,
			@RequestParam(required = false) Nendoroid.Gender gender,
			@RequestParam(defaultValue = "false") boolean missingGender,
			@RequestParam(defaultValue = "false") boolean guessedGender,
			@RequestParam(defaultValue = "number_desc") String sort, @RequestParam(defaultValue = "1") int page,
			@RequestParam(defaultValue = "48") int size) {
		Sort order = switch (sort) {
			case "number_desc" -> Sort.by(Sort.Order.desc("numberValue"), Sort.Order.desc("number"));
			case "number_asc" -> Sort.by(Sort.Order.asc("numberValue"), Sort.Order.asc("number"));
			default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "sort: number_desc|number_asc");
		};
		PageRequest pageable = PageRequest.of(Math.max(page, 1) - 1, Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
				order);
		return PageResponse.of(nendoroids.search(parser.parse(q), workId, missingKo, guessedKo, gender,
				missingGender, guessedGender, pageable), NendoroidItem::of);
	}

	/** 번호 여러 개를 한 번에. 받은 순서대로 돌려주고, 없는 번호는 뺀다. */
	@GetMapping("/nendoroids/batch")
	@Transactional(readOnly = true)
	public List<NendoroidItem> batch(@RequestParam List<String> numbers) {
		List<String> keys = numbers.stream().map(n -> n.strip().toLowerCase(Locale.ROOT)).distinct().limit(MAX_BATCH).toList();
		Map<String, Nendoroid> found = nendoroids.findByNumberIn(keys)
			.stream()
			.collect(Collectors.toMap(Nendoroid::getNumber, n -> n));
		return keys.stream().map(found::get).filter(Objects::nonNull).map(NendoroidItem::of).toList();
	}

	/** 쇼핑몰 상품명으로 찾는다. 가까운 순서로 여섯까지. */
	@GetMapping("/nendoroids/match")
	public List<NendoroidItem> match(@RequestParam String title) {
		return title.length() > 300 ? List.of() : matcher.find(title).stream().map(NendoroidItem::of).toList();
	}

	/**
	 * 굿스마일 공식 상품 번호로 찾는다. 두 종이 든 세트면 둘 다 준다.
	 * @param name 링크에 함께 적힌 일본어 상품명. 옛 상품은 새 사이트에서 번호가 달라, 번호로 못 찾으면 이름으로 찾는다
	 */
	@GetMapping("/nendoroids/by-product")
	@Transactional(readOnly = true)
	public List<NendoroidItem> byProduct(@RequestParam Nendoroid.Site site, @RequestParam long productId,
			@RequestParam(required = false) String name) {
		List<Nendoroid> found = nendoroids.findBySiteAndProductIdOrderByNumberValue(site, productId);
		if (found.isEmpty() && name != null && !name.isBlank()) {
			List<Nendoroid> sameName = nendoroids.findByNameJa(name.strip());
			// 이름이 같은 다른 넨도로이드가 있으면 어느 것인지 알 수 없다.
			found = sameName.size() == 1 ? sameName : List.of();
		}
		return found.stream().map(NendoroidItem::of).toList();
	}

	@GetMapping("/nendoroids/{number}")
	@Transactional(readOnly = true)
	public NendoroidDetail detail(@PathVariable String number) {
		return toDetail(find(number));
	}

	@PostMapping("/admin/nendoroids/sync")
	public ResponseEntity<NendoroidSyncService.Status> startSync(
			@RequestHeader(name = "X-Admin-Token", required = false) String token,
			@RequestParam(defaultValue = "0") int limit) {
		admin.authorize(token);
		boolean started = sync.start(limit);
		return ResponseEntity.status(started ? HttpStatus.ACCEPTED : HttpStatus.CONFLICT).body(sync.status());
	}

	@GetMapping("/admin/nendoroids/status")
	public NendoroidSyncService.Status status(@RequestHeader(name = "X-Admin-Token", required = false) String token) {
		admin.authorize(token);
		return sync.status();
	}

	/** 쇼핑몰 상품명으로 한글 이름을 다시 맞춘다 (수집 없이). */
	@PostMapping("/admin/nendoroids/relink")
	public Map<String, Integer> relink(@RequestHeader(name = "X-Admin-Token", required = false) String token) {
		admin.authorize(token);
		return Map.of("changed", linker.relink());
	}

	/** 성별을 직접 정한다. 이후 추정값이 덮어쓰지 않는다. */
	@PutMapping("/admin/nendoroids/{number}/gender")
	@Transactional
	public NendoroidItem editGender(@RequestHeader(name = "X-Admin-Token", required = false) String token,
			@PathVariable String number, @RequestBody GenderEdit edit) {
		admin.authorize(token);
		Nendoroid nendoroid = find(number);
		nendoroid.editGender(edit.gender());
		return NendoroidItem.of(nendoroid);
	}

	/** 한글 이름·작품을 직접 적는다. 이후 자동 매칭과 번역이 덮어쓰지 않는다. */
	@PatchMapping("/admin/nendoroids/{number}")
	@Transactional
	public NendoroidDetail edit(@RequestHeader(name = "X-Admin-Token", required = false) String token,
			@PathVariable String number, @RequestBody KoreanEdit edit) {
		admin.authorize(token);
		Nendoroid nendoroid = find(number);
		String seriesKo = blankToNull(edit.seriesKo());
		// 작품을 따로 고르지 않았으면 적은 작품명과 같은 우리 작품에 연결한다.
		Work work = edit.workId() != null
				? works.findById(edit.workId())
					.orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "없는 작품"))
				: seriesKo != null ? works.findByNormKey(TextKeys.normalize(seriesKo)).orElse(null) : null;
		nendoroid.editKorean(blankToNull(edit.nameKo()), seriesKo != null ? seriesKo : work != null ? work.getTitle() : null,
				work);
		return toDetail(nendoroid);
	}

	private Nendoroid find(String number) {
		return nendoroids.findByNumber(number.toLowerCase(Locale.ROOT))
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
	}

	private NendoroidDetail toDetail(Nendoroid n) {
		List<Offer> offers = products.findByNendoroidNumberOrderByPriceAsc(n.getNumber())
			.stream()
			.sorted(Comparator.comparing(Product::isSoldOut))
			.map(this::toOffer)
			.toList();
		return new NendoroidDetail(NendoroidItem.of(n), n.getSeriesJa(), n.getSeriesKo(), n.isKoManual(),
				n.getRerelease(), n.getSculptor(), n.getOfficialUrl(), offers);
	}

	private Offer toOffer(Product p) {
		return new Offer(p.getId(), p.getTitle(), p.getPrice(), p.getProductUrl(),
				new SourceRef(p.getSource(), registry.displayName(p.getSource())), p.isPreorder(), p.isSoldOut());
	}

	private static String blankToNull(String s) {
		return s == null || s.isBlank() ? null : s.strip();
	}
}
