package world.subculture.api.crawl;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;

import world.subculture.api.catalog.WorkCatalog;
import world.subculture.api.crawl.animate.AnimateKoreaCrawler;
import world.subculture.api.crawl.cafe24.Cafe24Crawler;
import world.subculture.api.crawl.naver.NaverShoppingCrawler;

/**
 * 설정으로 켜진 크롤러 목록. 순서가 실행 순서다: 작품명을 직접 알려주는 쇼핑몰을 먼저 돌려야
 * 뒤의 쇼핑몰 상품을 상품명으로 작품에 맞출 수 있다.
 */
@Component
public class CrawlerRegistry {

	private final List<SiteCrawler> crawlers;

	public CrawlerRegistry(CrawlProperties properties, PoliteFetcher fetcher, WorkCatalog workCatalog) {
		List<SiteCrawler> list = new ArrayList<>();
		if (properties.animate().enabled()) {
			list.add(new AnimateKoreaCrawler(properties.animate(), fetcher));
		}
		properties.cafe24()
			.stream()
			.filter(CrawlProperties.Cafe24Shop::enabled)
			.sorted((a, b) -> Boolean.compare(hasWorkCategories(b), hasWorkCategories(a)))
			.forEach(shop -> list.add(new Cafe24Crawler(shop, fetcher)));
		// 공식 API 소스는 앞에서 모은 작품명을 검색어로 쓰므로 맨 뒤에 둔다. 키가 없으면 꺼진다.
		if (!properties.naver().clientId().isBlank() && !properties.naver().clientSecret().isBlank()) {
			list.add(new NaverShoppingCrawler(properties.naver(), fetcher, workCatalog));
		}
		this.crawlers = List.copyOf(list);
	}

	private static boolean hasWorkCategories(CrawlProperties.Cafe24Shop shop) {
		return shop.workCategorySelector() != null && !shop.workCategorySelector().isBlank();
	}

	public List<SiteCrawler> all() {
		return crawlers;
	}

	public Optional<SiteCrawler> find(String id) {
		return crawlers.stream().filter(c -> c.id().equals(id)).findFirst();
	}

	public String displayName(String id) {
		return find(id).map(SiteCrawler::displayName).orElse(id);
	}
}
