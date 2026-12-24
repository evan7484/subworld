package world.subculture.api.crawl;

import world.subculture.api.catalog.ProductType;

/**
 * 크롤러가 목록 페이지에서 읽어낸 상품 한 건.
 *
 * @param workTitle 쇼핑몰이 알려준 작품명. 모르면 null (상품명으로 매칭을 시도한다)
 * @param requireWork true면 어느 작품에도 연결되지 않을 때 저장하지 않는다 (서브컬쳐와 무관한 상품이 섞인 카테고리용)
 * @param seller 실제 판매처 이름. 소스 자체가 판매처면 null
 */
public record CrawledProduct(String externalId, String title, ProductType type, String subCategory, Integer price,
		String imageUrl, String productUrl, String workTitle, boolean requireWork, String seller) {

	public CrawledProduct(String externalId, String title, ProductType type, String subCategory, Integer price,
			String imageUrl, String productUrl, String workTitle) {
		this(externalId, title, type, subCategory, price, imageUrl, productUrl, workTitle, false, null);
	}

	public CrawledProduct(String externalId, String title, ProductType type, String subCategory, Integer price,
			String imageUrl, String productUrl, String workTitle, boolean requireWork) {
		this(externalId, title, type, subCategory, price, imageUrl, productUrl, workTitle, requireWork, null);
	}
}
