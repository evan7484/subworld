package world.subculture.api.crawl.naver;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import world.subculture.api.catalog.WorkCatalog;
import world.subculture.api.crawl.CrawlProperties;
import world.subculture.api.crawl.CrawlProperties.NaverSearch;
import world.subculture.api.crawl.CrawledProduct;
import world.subculture.api.crawl.PoliteFetcher;
import world.subculture.api.crawl.SiteCrawler;

/**
 * 네이버 쇼핑 검색 API(공식)로, 직접 크롤링을 허용하지 않는 판매처의 상품을 가져온다:
 * 의류 브랜드 콜라보(SPAO 등), YES24·알라딘 음반 등. 무엇을 찾을지는 설정({@link NaverSearch})이 정한다.
 */
public class NaverShoppingCrawler implements SiteCrawler {

	private static final Logger log = LoggerFactory.getLogger(NaverShoppingCrawler.class);

	private static final int PAGE_SIZE = 100;

	private final CrawlProperties.Naver config;

	private final PoliteFetcher fetcher;

	private final WorkCatalog workCatalog;

	public NaverShoppingCrawler(CrawlProperties.Naver config, PoliteFetcher fetcher, WorkCatalog workCatalog) {
		this.config = config;
		this.fetcher = fetcher;
		this.workCatalog = workCatalog;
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
		List<String> works = workCatalog.popularTitles(config.maxWorks());
		for (NaverSearch search : config.searches()) {
			Set<String> queries = expandQueries(search, works);
			log.info("[{}] {} 검색어 {}개", id(), search.type(), queries.size());
			for (String query : queries) {
				run(query, search, sink);
			}
		}
	}

	/** 검색어 틀의 {brand}, {work}를 채운다. 순서를 유지하고 중복은 뺀다. */
	static Set<String> expandQueries(NaverSearch search, List<String> works) {
		Set<String> queries = new LinkedHashSet<>();
		List<String> brands = search.brands().isEmpty() ? List.of("") : search.brands();
		for (String template : search.queries()) {
			boolean perWork = template.contains("{work}");
			for (String brand : template.contains("{brand}") ? brands : List.of("")) {
				String withBrand = template.replace("{brand}", brand);
				if (!perWork) {
					queries.add(withBrand.strip());
					continue;
				}
				for (String work : works) {
					if (!search.excludeWorks().contains(work)) {
						queries.add(withBrand.replace("{work}", work).strip());
					}
				}
			}
		}
		queries.remove("");
		return queries;
	}

	private void run(String query, NaverSearch search, Consumer<CrawledProduct> sink) {
		String url = config.endpoint() + "?query=" + URLEncoder.encode(query, StandardCharsets.UTF_8) + "&display="
				+ PAGE_SIZE + "&start=1&sort=sim";
		try {
			String body = fetcher.getApi(url, Map.of("X-Naver-Client-Id", config.clientId(), "X-Naver-Client-Secret",
					config.clientSecret()));
			NaverShoppingParser.parse(body, search).forEach(sink);
		}
		catch (IOException e) {
			log.warn("[{}] '{}' 검색 실패: {}", id(), query, e.toString());
		}
	}
}
