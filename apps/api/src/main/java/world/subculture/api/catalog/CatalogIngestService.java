package world.subculture.api.catalog;

import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import world.subculture.api.crawl.CrawledProduct;

/** 크롤러가 넘긴 상품을 (source, externalId) 기준으로 넣거나 갱신한다. */
@Service
public class CatalogIngestService {

	private final ProductRepository products;

	private final WorkRepository works;

	private final WorkResolver workResolver;

	public CatalogIngestService(ProductRepository products, WorkRepository works, WorkResolver workResolver) {
		this.products = products;
		this.works = works;
		this.workResolver = workResolver;
	}

	/** @return 저장했으면 true. 작품 연결이 필수인데 맞는 작품이 없어 건너뛰었으면 false */
	@Transactional
	public boolean ingest(String source, CrawledProduct item) {
		Instant now = Instant.now();
		Work work = item.workTitle() != null ? workResolver.findOrCreate(item.workTitle())
				: workResolver.matchByProductTitle(item.title()).orElse(null);
		if (work == null && item.requireWork()) {
			// 예전 실행에서 잘못 연결돼 들어온 상품이면 치운다.
			products.findBySourceAndExternalId(source, item.externalId()).ifPresent(products::delete);
			return false;
		}
		if (work != null && work.getImageUrl() == null && item.imageUrl() != null) {
			work.setImageUrl(item.imageUrl());
		}
		Product product = products.findBySourceAndExternalId(source, item.externalId())
			.orElseGet(() -> new Product(source, item.externalId(), now));
		product.update(truncate(item.title(), 500), item.type(), item.subCategory(), item.price(), item.imageUrl(),
				item.productUrl(), item.seller(), work, now);
		products.save(product);
		return true;
	}

	/** 크롤링이 끝난 뒤: 나중에 생긴 작품에 미분류 상품을 다시 맞춰 보고 작품별 상품 수를 갱신한다. */
	@Transactional
	public void finishCrawl() {
		for (Product orphan : products.findByWorkIsNull()) {
			workResolver.matchByProductTitle(orphan.getTitle()).ifPresent(work -> {
				orphan.setWork(work);
				if (work.getImageUrl() == null) {
					work.setImageUrl(orphan.getImageUrl());
				}
			});
		}
		products.flush();
		works.refreshProductCounts();
	}

	private static String truncate(String text, int max) {
		return text.length() <= max ? text : text.substring(0, max);
	}
}
