package world.subculture.api.nendoroid;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import org.jsoup.nodes.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import jakarta.annotation.PreDestroy;
import world.subculture.api.crawl.CrawlService;
import world.subculture.api.figure.FigureLinker;
import world.subculture.api.crawl.PoliteFetcher;
import world.subculture.api.nendoroid.GoodSmileParser.ListItem;
import world.subculture.api.nendoroid.NendoroidIndex.Entry;

/**
 * 공식 사이트에서 넨도로이드 정보를 읽어 온다.
 *
 * 색인에 있는 번호는 상품 페이지를 하나씩 읽고, 색인보다 새로운 번호는 새 사이트의 최근 상품 목록에서 찾는다.
 * 이미 저장한 번호는 색인의 상품이 달라졌을 때만 다시 읽으므로 중간에 멈춰도 다음 실행이 이어서 한다.
 */
@Service
public class NendoroidSyncService {

	private static final Logger log = LoggerFactory.getLogger(NendoroidSyncService.class);

	/**
	 * 조건 없는 전체 상품 목록(최근 등록순). 넨도로이드 분류로 찾으면 한정판 등이 빠지고, 검색어를 넣으면 순서가 흔들려서
	 * 전체에서 이름으로 고른다.
	 */
	private static final String LIST_FILTER = "{\"search_keyword\":\"\",\"search_over18\":false,\"search_category\":[],"
			+ "\"search_maker\":[],\"search_title\":[],\"search_status\":\"\",\"release_date_from\":\"\","
			+ "\"release_date_to\":\"\",\"search_bonus\":false,\"search_exclusive\":false,\"search_sale\":false,"
			+ "\"search_sales_origin\":false,\"tag\":[]}";

	private static final int LIST_PAGE_SIZE = 60;

	/** 이번 달부터 몇 달 뒤까지 찾을지. 예약은 보통 1년 안쪽으로 받는다. */
	private static final int UPCOMING_MONTHS = 18;

	private final PoliteFetcher fetcher;

	private final NendoroidIndex index;

	private final NendoroidRepository nendoroids;

	private final NendoroidLinker linker;

	private final FigureLinker figures;

	private final NendoroidProperties properties;

	private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "nendoroid-sync");
		t.setDaemon(true);
		return t;
	});

	private final AtomicBoolean running = new AtomicBoolean();

	private final AtomicInteger savedInRun = new AtomicInteger();

	private volatile String lastError;

	public NendoroidSyncService(PoliteFetcher fetcher, NendoroidIndex index, NendoroidRepository nendoroids,
			NendoroidLinker linker, NendoroidProperties properties, CrawlService crawlService, FigureLinker figures) {
		this.figures = figures;
		// 매일 크롤링이 끝나면 새 번호를 확인한다. 새 번호가 없으면 상품명 연결만 다시 한다.
		crawlService.onCrawlFinished(() -> {
			if (!properties.syncWithCrawl() || !start(0)) {
				linker.relink();
			}
			figures.relink();
		});
		this.fetcher = fetcher;
		this.index = index;
		this.nendoroids = nendoroids;
		this.linker = linker;
		this.properties = properties;
	}

	public record Status(boolean running, int savedInRun, long total, long withKorean, int indexed, String lastError) {
	}

	public Status status() {
		return new Status(running.get(), savedInRun.get(), nendoroids.count(), nendoroids.countByNameKoIsNotNull(),
				index.entries().size(), lastError);
	}

	/**
	 * 백그라운드로 수집을 시작한다.
	 *
	 * @param limit 이번에 새로 읽을 상품 페이지 수 상한. 0이면 설정값
	 * @return 이미 실행 중이면 false
	 */
	public boolean start(int limit) {
		if (!running.compareAndSet(false, true)) {
			return false;
		}
		savedInRun.set(0);
		lastError = null;
		executor.submit(() -> {
			try {
				run(limit > 0 ? limit : properties.maxPerRun());
			}
			catch (RuntimeException e) {
				lastError = e.toString();
				log.error("넨도로이드 수집 실패 ({}건 저장 후)", savedInRun.get(), e);
			}
			finally {
				running.set(false);
			}
		});
		return true;
	}

	void run(int limit) {
		Map<String, Nendoroid> stored = new HashMap<>();
		nendoroids.findAll().forEach(n -> stored.put(NendoroidIndex.key(n.getNumber()), n));
		List<Entry> targets = new ArrayList<>();
		// 새 번호부터: 최근 발매분이 먼저 보이는 편이 쓸모 있다.
		targets.addAll(newFromOfficialList(stored.keySet()));
		List<Entry> backlog = index.entries().stream().filter(e -> {
			Nendoroid n = stored.get(NendoroidIndex.key(e.number()));
			return n == null || n.getProductId() != e.productId() || n.getSite() != e.site();
		}).toList();
		targets.addAll(backlog.reversed());
		log.info("넨도로이드 수집 시작: 읽을 번호 {}개 (상한 {})", targets.size(), limit == 0 ? "없음" : limit);

		for (Entry entry : targets) {
			if (limit > 0 && savedInRun.get() >= limit) {
				break;
			}
			if (Thread.currentThread().isInterrupted()) {
				return;
			}
			try {
				if (fetchAndSave(entry, stored.get(NendoroidIndex.key(entry.number())))) {
					savedInRun.incrementAndGet();
				}
			}
			catch (IOException | RuntimeException e) {
				// 한 상품이 실패해도 나머지는 계속한다. 저장되지 않았으니 다음 실행에서 다시 시도된다.
				log.warn("넨도로이드 {} ({}) 읽기 실패: {}", entry.number(), entry.site().productUrl(entry.productId()),
						e.toString());
			}
		}
		updateUpcoming();
		linker.relink();
		// 번호가 새로 확인된 넨도로이드 상품을 피규어 묶음에서 뺀다.
		figures.relink();
		log.info("넨도로이드 수집 완료: {}건 저장, 전체 {}건", savedInRun.get(), nendoroids.count());
	}

	/**
	 * 공식 목록을 발매월로 찾아 앞으로의 발매 예정 월을 맞춘다. 발매가 밀리면 다음 실행에서 새 달로 바뀐다. 상품 페이지에는
	 * 발매월이 없다. 한 달이라도 못 읽으면 잘못 지우지 않도록 아무것도 바꾸지 않는다.
	 */
	void updateUpcoming() {
		Map<String, String> months = new HashMap<>();
		YearMonth now = YearMonth.now(ZoneId.of("Asia/Seoul"));
		try {
			for (int i = 0; i < UPCOMING_MONTHS; i++) {
				String month = now.plusMonths(i).toString();
				String filter = LIST_FILTER.replace("\"release_date_from\":\"\"", "\"release_date_from\":\"" + month + "\"")
					.replace("\"release_date_to\":\"\"", "\"release_date_to\":\"" + month + "\"");
				for (int page = 0, total = 1; page * LIST_PAGE_SIZE < total; page++) {
					Document doc = fetcher.get(listUrl(filter, page));
					total = GoodSmileParser.parseComListTotal(doc);
					if (total < 0) {
						throw new IOException(month + " 목록의 전체 건수를 못 읽음");
					}
					// 여러 달에 걸린 상품은 가장 이른 달을 쓴다.
					GoodSmileParser.parseComList(doc)
						.forEach(item -> months.putIfAbsent(NendoroidIndex.key(item.number()), month));
				}
			}
		}
		catch (IOException e) {
			log.warn("넨도로이드 발매 예정 월 읽기 실패: {}", e.toString());
			return;
		}
		if (months.isEmpty()) {
			log.warn("넨도로이드 발매 예정 월을 하나도 못 찾음. 바꾸지 않는다");
			return;
		}
		List<Nendoroid> changed = nendoroids.findAll().stream().filter(n -> {
			String month = months.get(NendoroidIndex.key(n.getNumber()));
			if (Objects.equals(month, n.getUpcomingMonth())) {
				return false;
			}
			n.setUpcomingMonth(month);
			return true;
		}).toList();
		nendoroids.saveAll(changed);
		log.info("넨도로이드 발매 예정 월: {}종, 바뀐 것 {}종", months.size(), changed.size());
	}

	private static String listUrl(String filter, int page) {
		return "https://www.goodsmile.com/ja/search/list?filter=" + URLEncoder.encode(filter, StandardCharsets.UTF_8)
				+ "&orderBy=1&limit=" + LIST_PAGE_SIZE + "&offset=" + page * LIST_PAGE_SIZE + "&couponId=null&searchIndex=-1";
	}

	/** 새 사이트의 최근 상품 목록에서 아직 모르는 번호를 찾는다. 색인에 있는 번호는 색인 쪽 주소를 쓴다. */
	private List<Entry> newFromOfficialList(Set<String> known) {
		Set<String> indexed = new HashSet<>();
		index.entries().forEach(e -> indexed.add(NendoroidIndex.key(e.number())));
		List<Entry> found = new ArrayList<>();
		Set<String> seen = new HashSet<>();
		for (int page = 0; page < properties.listPages(); page++) {
			Document doc;
			try {
				doc = fetcher.get(listUrl(LIST_FILTER, page));
			}
			catch (IOException e) {
				log.warn("넨도로이드 공식 목록 {}쪽 읽기 실패: {}", page + 1, e.toString());
				break;
			}
			List<ListItem> items = GoodSmileParser.parseComList(doc);
			for (ListItem item : items) {
				String key = NendoroidIndex.key(item.number());
				if (!known.contains(key) && !indexed.contains(key) && seen.add(key)) {
					found.add(new Entry(item.number(), item.productId(), Nendoroid.Site.COM));
				}
			}
			int total = GoodSmileParser.parseComListTotal(doc);
			if (items.isEmpty() || (total >= 0 && (page + 1) * LIST_PAGE_SIZE >= total)) {
				break;
			}
		}
		return found;
	}

	private boolean fetchAndSave(Entry entry, Nendoroid stored) throws IOException {
		Document doc = fetcher.get(entry.site().productUrl(entry.productId()));
		Optional<OfficialProduct> official = entry.site() == Nendoroid.Site.INFO ? GoodSmileParser.parseInfoProduct(doc)
				: GoodSmileParser.parseComProduct(doc);
		if (official.isEmpty()) {
			log.warn("넨도로이드 {}: 상품 정보를 못 읽음 ({})", entry.number(), doc.location());
			return false;
		}
		Nendoroid nendoroid = stored;
		if (nendoroid == null) {
			nendoroid = new Nendoroid(entry.number(), entry.productId(), entry.site());
			nendoroid.applyOfficial(official.get(), Instant.now());
		}
		else {
			nendoroid.correctOfficial(entry.productId(), entry.site(), official.get(), Instant.now());
		}
		nendoroids.save(nendoroid);
		return true;
	}

	@PreDestroy
	void shutdown() {
		executor.shutdownNow();
	}
}
