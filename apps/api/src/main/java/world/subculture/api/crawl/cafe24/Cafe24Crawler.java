package world.subculture.api.crawl.cafe24;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import org.jsoup.nodes.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import world.subculture.api.catalog.ProductType;
import world.subculture.api.crawl.CrawlProperties.Cafe24Shop;
import world.subculture.api.crawl.CrawlProperties.Category;
import world.subculture.api.crawl.CrawlProperties.WorkMenu;
import world.subculture.api.crawl.CrawledProduct;
import world.subculture.api.crawl.PoliteFetcher;
import world.subculture.api.crawl.SiteCrawler;

/** Cafe24 호스팅 쇼핑몰 하나를 설정({@link Cafe24Shop})대로 수집한다. */
public class Cafe24Crawler implements SiteCrawler {

	private static final Logger log = LoggerFactory.getLogger(Cafe24Crawler.class);

	private final Cafe24Shop shop;

	private final PoliteFetcher fetcher;

	private final Pattern workTitlePattern;

	private final Pattern excludeTitle;

	/** 종류가 정해진 분류(피규어)에서 받은 상품. 작품별 분류에 또 나와도 그 종류를 지킨다. */
	private final Map<String, ProductType> knownTypes = new HashMap<>();

	public Cafe24Crawler(Cafe24Shop shop, PoliteFetcher fetcher) {
		this.shop = shop;
		this.fetcher = fetcher;
		this.workTitlePattern = shop.workTitlePattern() == null || shop.workTitlePattern().isBlank() ? null
				: Pattern.compile(shop.workTitlePattern());
		this.excludeTitle = shop.excludeTitlePattern() == null || shop.excludeTitlePattern().isBlank() ? null
				: Pattern.compile(shop.excludeTitlePattern());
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
		knownTypes.clear();
		List<Category> categories = new ArrayList<>(shop.categories());
		List<Category> extras = new ArrayList<>();
		if (shop.workCategorySelector() != null && !shop.workCategorySelector().isBlank()) {
			discoverCategories(categories, extras);
		}
		for (WorkMenu menu : shop.workMenus()) {
			try {
				Map<String, String> found = Cafe24Parser.parseWorkCategories(fetcher.get(shop.baseUrl() + menu.page()),
						menu.selector());
				// "블루 록(BLUE LOCK)"처럼 뒤에 붙은 다른 표기는 뗀다.
				found.replaceAll((path, name) -> name.replaceFirst("(?<=\\S)\\s*\\([^()]*\\)$", ""));
				categories.addAll(workCategories(found, menu.type()));
			}
			catch (IOException e) {
				log.warn("[{}] 작품별 메뉴 {} 실패: {}", id(), menu.page(), e.toString());
			}
		}
		log.info("[{}] 카테고리 {}개 수집", id(), categories.size() + extras.size());
		Set<String> unconditional = new HashSet<>();
		for (Category category : categories) {
			crawlCategory(category, category.requireWork(), unconditional, sink);
		}
		// 작품별 분류에서 받은 상품을 또 받으면 쇼핑몰이 알려 준 작품을 잃는다.
		for (Category category : extras) {
			crawlCategory(category, true, unconditional, sink);
		}
	}

	private void discoverCategories(List<Category> works, List<Category> extras) {
		Document page;
		try {
			page = fetcher.get(shop.baseUrl() + shop.workCategoryPage());
		}
		catch (IOException e) {
			log.warn("[{}] 작품별 카테고리 목록 실패: {}", id(), e.toString());
			return;
		}
		works.addAll(workCategories(Cafe24Parser.parseWorkCategories(page, shop.workCategorySelector()), null));
		if (shop.extraCategorySelector() != null && !shop.extraCategorySelector().isBlank()) {
			Cafe24Parser.parseWorkCategories(page, shop.extraCategorySelector())
				.keySet()
				.stream()
				.limit(shop.maxWorkCategories() > 0 ? shop.maxWorkCategories() : Long.MAX_VALUE)
				.forEach(path -> extras.add(new Category(path, null, null, false)));
		}
	}

	private List<Category> workCategories(Map<String, String> found, ProductType type) {
		List<Category> result = new ArrayList<>();
		for (Map.Entry<String, String> entry : found.entrySet()) {
			if (shop.excludeWorks().contains(entry.getValue())) {
				continue;
			}
			if (shop.maxWorkCategories() > 0 && result.size() >= shop.maxWorkCategories()) {
				break;
			}
			result.add(new Category(entry.getKey(), type, entry.getValue(), false));
		}
		return result;
	}

	private CrawledProduct withKnownType(CrawledProduct item, ProductType categoryType) {
		if (categoryType != null) {
			knownTypes.put(item.externalId(), item.type());
			return item;
		}
		ProductType known = knownTypes.get(item.externalId());
		if (known == null || known == item.type() || item.type() != shop.defaultType()) {
			return item;
		}
		return new CrawledProduct(item.externalId(), item.title(), known, item.subCategory(), item.price(),
				item.imageUrl(), item.productUrl(), item.workTitle(), item.maker(), item.requireWork());
	}

	private CrawledProduct withPacking(CrawledProduct item) {
		if (item.type() != ProductType.GACHA || item.subCategory() != null || shop.gachaPacking() == null) {
			return item;
		}
		return new CrawledProduct(item.externalId(), item.title(), item.type(), shop.gachaPacking(), item.price(),
				item.imageUrl(), item.productUrl(), item.workTitle(), item.maker(), item.requireWork());
	}

	/**
	 * @param skipKnown true면 앞 분류에서 이미 받은 상품을 건너뛴다
	 * @param unconditional 작품 조건 없이 이미 받은 상품. 작품이 있어야만 받는 분류에 또 나오면 건너뛴다. 넘기면 작품이 없다고
	 * 지워졌다가 다음 수집 때 새 상품으로 생겨 가격 기록이 끊긴다
	 */
	private void crawlCategory(Category category, boolean skipKnown, Set<String> unconditional,
			Consumer<CrawledProduct> sink) {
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
					if (skipKnown && unconditional.contains(item.externalId())) {
						continue;
					}
					if (excludeTitle != null && excludeTitle.matcher(item.title()).find()) {
						continue;
					}
					if (!category.requireWork()) {
						unconditional.add(item.externalId());
					}
					sink.accept(withPacking(withKnownType(item, category.type())));
				}
			}
			if (!anyNew) {
				return;
			}
		}
	}
}
