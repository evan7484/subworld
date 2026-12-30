package world.subculture.api.crawl;

import world.subculture.api.catalog.ProductType;

/**
 * 크롤러가 목록 페이지에서 읽어낸 상품 한 건.
 *
 * @param workTitle 쇼핑몰이 알려준 작품명. 모르면 null (상품명으로 매칭을 시도한다)
 * @param maker 쇼핑몰이 따로 적어 준 제조사. 없으면 null (상품명에서 읽는다)
 * @param soldOut 품절인지. 쇼핑몰의 표시로 알 수 없으면 null
 * @param requireWork true면 어느 작품에도 연결되지 않을 때 저장하지 않는다 (서브컬쳐와 무관한 상품이 섞인 카테고리용)
 */
public record CrawledProduct(String externalId, String title, ProductType type, String subCategory, Integer price,
		String imageUrl, String productUrl, String workTitle, String maker, boolean requireWork, Boolean soldOut) {

	public CrawledProduct(String externalId, String title, ProductType type, String subCategory, Integer price,
			String imageUrl, String productUrl, String workTitle, String maker, boolean requireWork) {
		this(externalId, title, type, subCategory, price, imageUrl, productUrl, workTitle, maker, requireWork, null);
	}

	public CrawledProduct withSoldOut(Boolean soldOut) {
		return new CrawledProduct(externalId, title, type, subCategory, price, imageUrl, productUrl, workTitle, maker,
				requireWork, soldOut);
	}

	public CrawledProduct withType(ProductType type) {
		return new CrawledProduct(externalId, title, type, subCategory, price, imageUrl, productUrl, workTitle, maker,
				requireWork, soldOut);
	}

	public CrawledProduct withSubCategory(String subCategory) {
		return new CrawledProduct(externalId, title, type, subCategory, price, imageUrl, productUrl, workTitle, maker,
				requireWork, soldOut);
	}

	public CrawledProduct(String externalId, String title, ProductType type, String subCategory, Integer price,
			String imageUrl, String productUrl, String workTitle, boolean requireWork) {
		this(externalId, title, type, subCategory, price, imageUrl, productUrl, workTitle, null, requireWork);
	}

	public CrawledProduct(String externalId, String title, ProductType type, String subCategory, Integer price,
			String imageUrl, String productUrl, String workTitle) {
		this(externalId, title, type, subCategory, price, imageUrl, productUrl, workTitle, null, false);
	}
}
