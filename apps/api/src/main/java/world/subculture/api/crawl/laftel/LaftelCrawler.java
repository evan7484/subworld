package world.subculture.api.crawl.laftel;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import world.subculture.api.crawl.CrawlProperties;
import world.subculture.api.crawl.CrawledProduct;
import world.subculture.api.crawl.PoliteFetcher;
import world.subculture.api.crawl.SiteCrawler;

/**
 * 라프텔 스토어. 목록 화면은 처음 30개만 주므로 사이트맵의 상품 페이지를 하나씩 읽는다. 수천 개를 매일 다 읽지 않도록 처음 보는 상품을
 * 먼저 읽고, 남은 몫으로 가장 오래전에 본 것부터 다시 읽는다.
 */
public class LaftelCrawler implements SiteCrawler {

	private static final Logger log = LoggerFactory.getLogger(LaftelCrawler.class);

	private final CrawlProperties.Laftel config;

	private final PoliteFetcher fetcher;

	private final Function<String, Map<String, Instant>> lastSeen;

	/** @param lastSeen 쇼핑몰 ID → (저장된 상품 번호 → 마지막으로 본 때) */
	public LaftelCrawler(CrawlProperties.Laftel config, PoliteFetcher fetcher,
			Function<String, Map<String, Instant>> lastSeen) {
		this.config = config;
		this.fetcher = fetcher;
		this.lastSeen = lastSeen;
	}

	@Override
	public String id() {
		return config.id();
	}

	@Override
	public String displayName() {
		return config.name();
	}

	@Override
	public void crawl(Consumer<CrawledProduct> sink) {
		Set<String> ids = new LinkedHashSet<>();
		try {
			for (String sitemap : LaftelParser.productSitemaps(fetcher.get(config.baseUrl() + "/sitemap.xml"))) {
				ids.addAll(LaftelParser.productIds(fetcher.get(sitemap)));
			}
		}
		catch (IOException e) {
			log.warn("[{}] 사이트맵 실패: {}", id(), e.toString());
		}
		List<String> targets = pick(ids, lastSeen.apply(id()), config.maxPerRun());
		log.info("[{}] 상품 {}개 중 {}개를 읽음", id(), ids.size(), targets.size());
		for (String product : targets) {
			String url = config.baseUrl() + "/products/" + product;
			try {
				CrawledProduct item = LaftelParser.parseProduct(fetcher.get(url), config.baseUrl(), product);
				if (item != null) {
					sink.accept(item);
				}
			}
			catch (IOException e) {
				log.warn("[{}] {} 실패: {}", id(), url, e.toString());
			}
		}
	}

	/** @param max 0이면 전부 */
	static List<String> pick(Set<String> ids, Map<String, Instant> lastSeen, int max) {
		List<String> order = new ArrayList<>(ids);
		order.sort(Comparator.comparing((String id) -> lastSeen.getOrDefault(id, Instant.EPOCH)));
		return max > 0 && order.size() > max ? order.subList(0, max) : order;
	}
}
