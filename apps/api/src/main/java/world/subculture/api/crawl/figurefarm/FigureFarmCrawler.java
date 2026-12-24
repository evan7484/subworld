package world.subculture.api.crawl.figurefarm;

import java.io.IOException;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import world.subculture.api.crawl.CrawlProperties;
import world.subculture.api.crawl.CrawledProduct;
import world.subculture.api.crawl.PoliteFetcher;
import world.subculture.api.crawl.SiteCrawler;

/** 피규어팜. "작품별" 분류를 따라가므로 상품마다 작품명을 그대로 얻는다. */
public class FigureFarmCrawler implements SiteCrawler {

	private static final Logger log = LoggerFactory.getLogger(FigureFarmCrawler.class);

	private final CrawlProperties.FigureFarm config;

	private final PoliteFetcher fetcher;

	private final Pattern excludeWork;

	public FigureFarmCrawler(CrawlProperties.FigureFarm config, PoliteFetcher fetcher) {
		this.config = config;
		this.fetcher = fetcher;
		this.excludeWork = Pattern.compile(config.excludeWorkPattern());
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
		Map<String, String> works = new LinkedHashMap<>();
		for (String indexPath : config.indexPaths()) {
			try {
				FigureFarmParser.parseWorks(fetcher.get(config.baseUrl() + indexPath)).forEach(works::putIfAbsent);
			}
			catch (IOException e) {
				log.warn("[{}] 작품 색인 {} 실패: {}", id(), indexPath, e.toString());
			}
		}
		log.info("[{}] 작품 {}개 발견", id(), works.size());
		int crawled = 0;
		for (Map.Entry<String, String> work : works.entrySet()) {
			if (excludeWork.matcher(work.getValue()).find()) {
				continue;
			}
			if (config.maxWorks() > 0 && crawled >= config.maxWorks()) {
				break;
			}
			crawled++;
			crawlWork(work.getKey(), work.getValue(), sink);
		}
	}

	private void crawlWork(String categoryNo, String workTitle, Consumer<CrawledProduct> sink) {
		Set<String> seen = new HashSet<>();
		for (int page = 1; page <= config.maxPagesPerWork(); page++) {
			String url = config.baseUrl() + "/shop/big_section.php?cno1=" + categoryNo + "&page=" + page;
			List<CrawledProduct> items;
			try {
				items = FigureFarmParser.parseList(fetcher.get(url), config.baseUrl(), workTitle);
			}
			catch (IOException e) {
				log.warn("[{}] {} 실패: {}", id(), url, e.toString());
				return;
			}
			boolean anyNew = false;
			for (CrawledProduct item : items) {
				if (seen.add(item.externalId())) {
					anyNew = true;
					sink.accept(item);
				}
			}
			if (!anyNew) {
				return;
			}
		}
	}
}
