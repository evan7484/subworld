package world.subculture.api.crawl;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import world.subculture.api.catalog.ProductType;

@ConfigurationProperties("crawler")
public record CrawlProperties(@DefaultValue("SubcultureWorldBot/0.1") String userAgent,
		@DefaultValue("1500") long delayMs, @DefaultValue("20000") int timeoutMs,
		@DefaultValue("false") boolean runOnStartup, @DefaultValue("0 0 4 * * *") String cron,
		@DefaultValue("") String adminToken, @DefaultValue Animate animate, @DefaultValue List<Cafe24Shop> cafe24) {

	/**
	 * @param maxBrands 수집할 작품(브랜드) 수 상한. 0이면 전부
	 */
	public record Animate(@DefaultValue("true") boolean enabled, @DefaultValue("animate-kr") String id,
			@DefaultValue("애니메이트 코리아") String name,
			@DefaultValue("https://www.animate-onlineshop.co.kr") String baseUrl, @DefaultValue("0") int maxBrands,
			@DefaultValue("3") int maxPagesPerBrand, @DefaultValue List<String> excludeBrands) {
	}

	/**
	 * Cafe24 호스팅 쇼핑몰 설정. 마크업이 공통이라 설정만 추가하면 새 쇼핑몰을 수집할 수 있다.
	 *
	 * @param workCategorySelector 홈 화면에서 "작품별 카테고리" 링크를 고르는 CSS 선택자. 링크 텍스트가 작품명이 된다
	 * @param workTitlePattern 상품명 앞부분에서 작품명을 뽑는 정규식(그룹 1이 작품명). 일치한 앞부분은 상품명에서 뗀다
	 * @param maxWorkCategories 작품별 카테고리 수집 상한. 0이면 전부
	 * @param categories 작품과 무관하게 고정으로 수집할 카테고리
	 */
	public record Cafe24Shop(String id, String name, String baseUrl, @DefaultValue("true") boolean enabled,
			@DefaultValue("ETC") ProductType defaultType, String workCategorySelector, String workTitlePattern,
			@DefaultValue List<String> excludeWorks, @DefaultValue("0") int maxWorkCategories,
			@DefaultValue("3") int maxPagesPerCategory, @DefaultValue List<Category> categories) {
	}

	/**
	 * @param path 목록 페이지 경로 (예: /category/OST/61/)
	 * @param type 이 카테고리의 기본 상품 종류. null이면 쇼핑몰 기본값
	 * @param work 이 카테고리 전체가 한 작품일 때의 작품명. 보통 null
	 */
	public record Category(String path, ProductType type, String work) {
	}
}
