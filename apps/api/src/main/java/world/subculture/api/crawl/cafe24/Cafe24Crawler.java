package world.subculture.api.crawl.cafe24;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import world.subculture.api.catalog.ProductType;
import world.subculture.api.crawl.CrawlProperties.Cafe24Shop;
import world.subculture.api.crawl.CrawlProperties.Category;
import world.subculture.api.crawl.CrawledProduct;
import world.subculture.api.crawl.PoliteFetcher;
import world.subculture.api.crawl.SiteCrawler;

/** Cafe24 호스팅 쇼핑몰 하나를 설정({@link Cafe24Shop})대로 수집한다. */
public class Cafe24Crawler implements SiteCrawler {

	private static final Logger log = LoggerFactory.getLogger(Cafe24Crawler.class);

	private final Cafe24Shop shop;

	private final PoliteFetcher fetcher;

	private final Pattern workTitlePattern;

	public Cafe24Crawler(Cafe24Shop shop, PoliteFetcher fetcher) {
		this.shop = shop;
		this.fetcher = fetcher;
		this.workTitlePattern = shop.workTitlePattern() == null || shop.workTitlePattern().isBlank() ? null
				: Pattern.compile(shop.workTitlePattern());
	}

	@Override
	public String id() {
		return shop.id();
	}

	@Override
	public String displayName() {
		return shop.name();
	}

	@Override
	public void crawl(Consumer<CrawledProduct> sink) {
		List<Category> categories = new ArrayList<>(shop.categories());
		if (shop.workCategorySelector() != null && !shop.workCategorySelector().isBlank()) {
			categories.addAll(discoverWorkCategories());
		}
		log.info("[{}] 카테고리 {}개 수집", id(), categories.size());
		Set<String> unconditional = new HashSet<>();
		for (Category category : categories) {
			crawlCategory(category, unconditional, sink);
		}
	}

	private List<Category> discoverWorkCategories() {
		Map<String, String> found;
		try {
			found = Cafe24Parser.parseWorkCategories(fetcher.get(shop.baseUrl() + shop.workCategoryPage()),
					shop.workCategorySelector());
		}
		catch (IOException e) {
			log.warn("[{}] 작품별 카테고리 목록 실패: {}", id(), e.toString());
			return List.of();
		}
		List<Category> result = new ArrayList<>();
		for (Map.Entry<String, String> entry : found.entrySet()) {
			if (shop.excludeWorks().contains(entry.getValue())) {
				continue;
			}
			if (shop.maxWorkCategories() > 0 && result.size() >= shop.maxWorkCategories()) {
				break;
			}
			result.add(new Category(entry.getKey(), null, entry.getValue(), false));
		}
		return result;
	}

	private CrawledProduct withPacking(CrawledProduct item) {
		if (item.type() != ProductType.GACHA || item.subCategory() != null || shop.gachaPacking() == null) {
			return item;
		}
		return new CrawledProduct(item.externalId(), item.title(), item.type(), shop.gachaPacking(), item.price(),
				item.imageUrl(), item.productUrl(), item.workTitle(), item.maker(), item.requireWork());
	}

	/**
	 * @param unconditional 작품 조건 없이 이미 받은 상품. 작품이 있어야만 받는 분류에 또 나오면 건너뛴다. 넘기면 작품이 없다고
	 * 지워졌다가 다음 수집 때 새 상품으로 생겨 가격 기록이 끊긴다
	 */
	private void crawlCategory(Category category, Set<String> unconditional, Consumer<CrawledProduct> sink) {
		ProductType type = category.type() != null ? category.type() : shop.defaultType();
		Set<String> seen = new HashSet<>();
		for (int page = 1; page <= shop.maxPagesPerCategory(); page++) {
			String url = shop.baseUrl() + category.path() + (category.path().contains("?") ? "&" : "?") + "page="
					+ page;
			List<CrawledProduct> items;
			try {
				items = Cafe24Parser.parseList(fetcher.get(url), shop.baseUrl(), type, category.work(),
						workTitlePattern, category.requireWork());
			}
			catch (IOException e) {
				log.warn("[{}] {} 실패: {}", id(), url, e.toString());
				return;
			}
			boolean anyNew = false;
			for (CrawledProduct item : items) {
				if (seen.add(item.externalId())) {
					anyNew = true;
					if (!category.requireWork()) {
						unconditional.add(item.externalId());
					}
					else if (unconditional.contains(item.externalId())) {
						continue;
					}
					sink.accept(withPacking(item));
				}
			}
			if (!anyNew) {
				return;
			}
		}
	}
}
