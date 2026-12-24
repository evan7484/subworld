package world.subculture.api.crawl.animate;

import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import world.subculture.api.catalog.ProductType;
import world.subculture.api.crawl.CrawlProperties;
import world.subculture.api.crawl.CrawledProduct;
import world.subculture.api.crawl.PoliteFetcher;
import world.subculture.api.crawl.SiteCrawler;

/** 애니메이트 코리아 온라인샵. 메뉴의 "브랜드"가 곧 작품이라 작품별 목록을 그대로 따라간다. */
public class AnimateKoreaCrawler implements SiteCrawler {

	private static final Logger log = LoggerFactory.getLogger(AnimateKoreaCrawler.class);

	private final CrawlProperties.Animate config;

	private final PoliteFetcher fetcher;

	public AnimateKoreaCrawler(CrawlProperties.Animate config, PoliteFetcher fetcher) {
		this.config = config;
		this.fetcher = fetcher;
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
		Map<String, String> brands;
		try {
			brands = AnimateKoreaParser.parseBrands(fetcher.get(config.baseUrl() + "/"));
		}
		catch (IOException e) {
			throw new IllegalStateException("애니메이트 작품 목록을 가져오지 못함", e);
		}
		log.info("[{}] 작품 {}개 발견", id(), brands.size());
		int crawled = 0;
		for (Map.Entry<String, String> brand : brands.entrySet()) {
			if (config.excludeBrands().contains(brand.getValue())) {
				continue;
			}
			if (config.maxBrands() > 0 && crawled >= config.maxBrands()) {
				break;
			}
			crawled++;
			crawlList("brandCd=" + brand.getKey(), brand.getValue(), ProductType.GOODS, sink);
		}
		// 브랜드를 먼저 돌아 작품을 만들어 둔 뒤라야 분류 목록의 상품을 상품명으로 작품에 맞출 수 있다.
		for (CrawlProperties.AnimateCategory category : config.categories()) {
			crawlList("cateCd=" + category.code(), null, category.type(), sink);
		}
	}

	/**
	 * @param listQuery 목록을 고르는 쿼리 (brandCd=120, cateCd=003)
	 * @param workTitle 목록 전체가 한 작품일 때의 작품명. 아니면 null
	 */
	private void crawlList(String listQuery, String workTitle, ProductType fallbackType,
			Consumer<CrawledProduct> sink) {
		Set<String> seen = new HashSet<>();
		for (int page = 1; page <= config.maxPagesPerBrand(); page++) {
			String url = config.baseUrl() + "/goods/goods_list.php?" + listQuery + "&page=" + page;
			List<CrawledProduct> items;
			try {
				items = AnimateKoreaParser.parseList(fetcher.get(url), config.baseUrl(), workTitle,
						fallbackType);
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
			// 마지막 페이지를 넘기면 같은 상품이 반복되거나 비어서 온다.
			if (!anyNew) {
				return;
			}
		}
	}
}
