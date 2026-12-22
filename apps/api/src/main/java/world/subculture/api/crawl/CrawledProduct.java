package world.subculture.api.crawl;

import world.subculture.api.catalog.ProductType;

/**
 * 크롤러가 목록 페이지에서 읽어낸 상품 한 건.
 *
 * @param workTitle 쇼핑몰이 알려준 작품명. 모르면 null (상품명으로 매칭을 시도한다)
 */
public record CrawledProduct(String externalId, String title, ProductType type, String subCategory, Integer price,
		String imageUrl, String productUrl, String workTitle) {
}
