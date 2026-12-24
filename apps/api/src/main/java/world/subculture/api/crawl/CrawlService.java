package world.subculture.api.crawl;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import jakarta.annotation.PreDestroy;
import world.subculture.api.catalog.CatalogIngestService;
import world.subculture.api.catalog.ProductRepository;

/** 크롤러를 순서대로 실행하고 이력을 남긴다. 한 번에 한 실행만 허용한다. */
@Service
public class CrawlService {

	private static final Logger log = LoggerFactory.getLogger(CrawlService.class);

	private final CrawlerRegistry registry;

	private final CatalogIngestService ingest;

	private final CrawlRunRepository runs;

	private final ProductRepository products;

	private final CrawlProperties properties;

	private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "crawler");
		t.setDaemon(true);
		return t;
	});

	private final AtomicBoolean running = new AtomicBoolean();

	/** 크롤링이 끝날 때마다 이어서 할 일 (넨도로이드 번호 연결 등). 순환 의존을 피하려고 등록받는다. */
	private final List<Runnable> afterCrawl = new java.util.concurrent.CopyOnWriteArrayList<>();

	public void onCrawlFinished(Runnable task) {
		afterCrawl.add(task);
	}

	public CrawlService(CrawlerRegistry registry, CatalogIngestService ingest, CrawlRunRepository runs,
			ProductRepository products, CrawlProperties properties) {
		this.registry = registry;
		this.ingest = ingest;
		this.runs = runs;
		this.products = products;
		this.properties = properties;
	}

	/**
	 * 백그라운드로 크롤링을 시작한다.
	 *
	 * @param sourceId 특정 쇼핑몰만 돌릴 때의 ID. null이면 전부
	 * @return 이미 실행 중이라 시작하지 못했으면 false
	 * @throws IllegalArgumentException 모르는 sourceId
	 */
	public boolean start(String sourceId) {
		List<SiteCrawler> targets = sourceId == null ? registry.all()
				: List.of(registry.find(sourceId)
					.orElseThrow(() -> new IllegalArgumentException("알 수 없는 source: " + sourceId)));
		if (!running.compareAndSet(false, true)) {
			return false;
		}
		executor.submit(() -> {
			try {
				targets.forEach(this::runOne);
				ingest.finishCrawl();
				afterCrawl.forEach(Runnable::run);
			}
			catch (RuntimeException e) {
				log.error("크롤링 마무리 실패", e);
			}
			finally {
				running.set(false);
			}
		});
		return true;
	}

	public boolean isRunning() {
		return running.get();
	}

	private void runOne(SiteCrawler crawler) {
		CrawlRun run = runs.save(new CrawlRun(crawler.id()));
		AtomicInteger count = new AtomicInteger();
		log.info("[{}] 크롤링 시작", crawler.id());
		try {
			crawler.crawl(item -> {
				try {
					if (ingest.ingest(crawler.id(), item)) {
						count.incrementAndGet();
					}
				}
				catch (RuntimeException e) {
					log.warn("[{}] 상품 저장 실패 {}: {}", crawler.id(), item.externalId(), e.toString());
				}
			});
			run.finish(CrawlRun.Status.SUCCEEDED, count.get(), null);
			log.info("[{}] 크롤링 완료: {}건", crawler.id(), count.get());
		}
		catch (RuntimeException e) {
			run.finish(CrawlRun.Status.FAILED, count.get(), e.toString());
			log.error("[{}] 크롤링 실패 ({}건 수집 후)", crawler.id(), count.get(), e);
		}
		runs.save(run);
	}

	@Scheduled(cron = "${crawler.cron:0 0 4 * * *}")
	void scheduled() {
		start(null);
	}

	@EventListener(ApplicationReadyEvent.class)
	void onReady() {
		if (properties.runOnStartup() && products.count() == 0) {
			log.info("상품이 없어 초기 크롤링을 시작함");
			start(null);
		}
	}

	@PreDestroy
	void shutdown() {
		executor.shutdownNow();
	}
}
