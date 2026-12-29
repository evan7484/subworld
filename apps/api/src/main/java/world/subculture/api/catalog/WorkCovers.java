package world.subculture.api.catalog;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import world.subculture.api.Jobs;
import world.subculture.api.catalog.ProductRepository.CoverCandidate;
import world.subculture.api.crawl.CrawlService;

/**
 * 작품 카드의 대표 사진을 고른다. 굿즈 사진에는 SAMPLE 글자가 찍힌 것이 많아서 캐릭터가 크게 보이는 피규어를 먼저
 * 쓴다. 피규어가 없는 작품은 수집할 때 처음 만난 사진을 그대로 둔다. 관리자가 고른 사진은 건드리지 않는다.
 */
@Service
public class WorkCovers {

	/** 번호가 빠른 넨도로이드일수록 주인공일 때가 많다. 그다음은 한 캐릭터가 크게 나온 피규어다. */
	private static final Comparator<CoverCandidate> BEST = Comparator.comparingInt(WorkCovers::rank)
		.thenComparingInt(WorkCovers::nendoroidOrder)
		.thenComparing(CoverCandidate::getId);

	private final ProductRepository products;

	private final WorkRepository works;

	private final CrawlService crawls;

	/** 크롤링 뒤에 불릴 때는 프록시를 거치지 않으므로 트랜잭션을 직접 연다. */
	private final TransactionTemplate transaction;

	public WorkCovers(ProductRepository products, WorkRepository works, CrawlService crawls,
			PlatformTransactionManager transactions) {
		this.transaction = new TransactionTemplate(transactions);
		this.products = products;
		this.works = works;
		this.crawls = crawls;
	}

	@EventListener(classes = ApplicationReadyEvent.class, condition = Jobs.ENABLED)
	public void onReady() {
		// 다른 후처리(넨도로이드 번호 연결 등)가 모두 등록된 뒤라서 그 다음에 돈다.
		crawls.onCrawlFinished(this::refresh);
		refresh();
	}

	public void refresh() {
		transaction.executeWithoutResult(status -> pickAll());
	}

	private void pickAll() {
		Map<Long, CoverCandidate> bestByWork = new HashMap<>();
		for (CoverCandidate candidate : products.findCoverCandidates()) {
			bestByWork.merge(candidate.getWorkId(), candidate, (a, b) -> BEST.compare(a, b) <= 0 ? a : b);
		}
		for (Work work : works.findAll()) {
			CoverCandidate best = bestByWork.get(work.getId());
			if (best != null) {
				work.applyAutoImage(best.getImageUrl());
			}
		}
	}

	private static int rank(CoverCandidate c) {
		if (c.getNendoroidNumber() != null) {
			return 0;
		}
		return switch (c.getFigureClass()) {
			case SCALE, POP_UP_PARADE -> 1;
			case PRIZE, ACTION -> 2;
			case null -> 3;
			// 여러 개가 한 장에 담긴 사진이 많다.
			case MINI -> 4;
			// 번호 없는 넨도로이드는 부품이나 돌 의상이다.
			case NENDOROID -> 5;
		};
	}

	/** "096a" → 96. 번호가 없으면 0. */
	private static int nendoroidOrder(CoverCandidate c) {
		String digits = c.getNendoroidNumber() == null ? "" : c.getNendoroidNumber().replaceAll("\\D.*", "");
		return digits.isEmpty() ? 0 : Integer.parseInt(digits);
	}
}
