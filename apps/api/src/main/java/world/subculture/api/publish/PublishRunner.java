package world.subculture.api.publish;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;

import world.subculture.api.Jobs;
import world.subculture.api.crawl.CrawlService;
import world.subculture.api.nendoroid.NendoroidSyncService;

/** 수집이 끝날 때마다, 또는 관리자가 시킬 때 공개 서버에 반영한다. */
@Service
public class PublishRunner {

	private static final Logger log = LoggerFactory.getLogger(PublishRunner.class);

	private final CatalogPublisher publisher;

	private final PublicEdits edits;

	private final PublishProperties properties;

	private final CrawlService crawls;

	private final NendoroidSyncService nendoroids;

	private final AtomicBoolean running = new AtomicBoolean();

	private volatile Status last = new Status(false, null, null, null);

	public record Status(boolean running, Instant finishedAt, Map<String, Long> changed, String error) {
	}

	public PublishRunner(CatalogPublisher publisher, PublicEdits edits, PublishProperties properties, CrawlService crawls,
			NendoroidSyncService nendoroids) {
		this.publisher = publisher;
		this.edits = edits;
		this.properties = properties;
		this.crawls = crawls;
		this.nendoroids = nendoroids;
	}

	/** 다른 후처리(번호 연결, 대표 사진 등)가 모두 등록된 뒤에 등록해 맨 마지막에 돈다. */
	@EventListener(classes = ApplicationReadyEvent.class, condition = Jobs.ENABLED)
	@Order(Ordered.LOWEST_PRECEDENCE)
	void register() throws java.io.IOException {
		publisher.pruneBackups();
		if (properties.enabled()) {
			crawls.onCrawlFinished(this::afterCrawl);
		}
	}

	private void afterCrawl() {
		try {
			// 새 넨도로이드 확인은 따로 돈다. 끝난 뒤의 내용을 보낸다.
			while (nendoroids.status().running()) {
				Thread.sleep(5000);
			}
		}
		catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			return;
		}
		if (running.compareAndSet(false, true)) {
			run();
		}
	}

	/** @return 이미 반영하는 중이면 false */
	public boolean start() {
		if (!running.compareAndSet(false, true)) {
			return false;
		}
		Thread.ofVirtual().name("publish").start(this::run);
		return true;
	}

	public boolean enabled() {
		return properties.enabled();
	}

	public Status status() {
		return new Status(running.get(), last.finishedAt(), last.changed(), last.error());
	}

	private void run() {
		try {
			List<Long> pulled = edits.pull();
			last = new Status(false, Instant.now(), publisher.publish(), null);
			edits.forget(pulled);
		}
		catch (Exception e) {
			log.error("공개 서버 반영 실패", e);
			last = new Status(false, Instant.now(), null, e.getMessage());
		}
		finally {
			running.set(false);
		}
	}
}
