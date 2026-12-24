package world.subculture.api.crawl;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import world.subculture.api.catalog.ProductType;

@ConfigurationProperties("crawler")
public record CrawlProperties(@DefaultValue("SubcultureWorldBot/0.1") String userAgent,
		@DefaultValue("1500") long delayMs, @DefaultValue("20000") int timeoutMs,
		@DefaultValue("false") boolean runOnStartup, @DefaultValue("0 0 4 * * *") String cron,
		@DefaultValue("") String adminToken, @DefaultValue("300") long apiDelayMs, @DefaultValue Animate animate,
		@DefaultValue List<Cafe24Shop> cafe24, @DefaultValue Naver naver) {

	/**
	 * 네이버 쇼핑 검색 API. 자체 크롤링을 허용하지 않는 판매처(YES24, 알라딘, SPAO 등)의
	 * 상품을 공식 API로 가져온다.
	 * 하루 호출 한도는 25,000회.
	 *
	 * @param clientId 네이버 개발자센터 애플리케이션의 Client ID. 비어 있으면 이 소스는 꺼진다
	 * @param maxWorks {work}가 들어간 검색어에 쓸 작품 수 (상품 많은 순)
	 */
	public record Naver(@DefaultValue("") String clientId, @DefaultValue("") String clientSecret,
			@DefaultValue("naver-shopping") String id, @DefaultValue("네이버쇼핑") String name,
			@DefaultValue("https://openapi.naver.com/v1/search/shop.json") String endpoint,
			@DefaultValue("100") int maxWorks, @DefaultValue List<NaverSearch> searches) {
	}

	/**
	 * 네이버 쇼핑 검색 묶음 하나. 결과는 항상 아는 작품과 맞는 상품만 저장한다.
	 *
	 * @param type 상품명에서 종류를 못 읽었을 때의 종류
	 * @param queries 검색어 틀. {work}는 작품명, {brand}는 brands의 각 값으로 바뀐다
	 * @param brands 비어 있지 않으면 브랜드·제조사·상품명에 이 중 하나가 들어간 상품만 받는다
	 * @param malls 비어 있지 않으면 판매처 이름에 이 중 하나가 들어간 상품만 받는다
	 * @param excludeWorks 일반 명사와 겹쳐 오탐이 나는 작품 (예: 의류 검색의 "원피스")
	 * @param classifyByTitle false면 상품명과 무관하게 항상 type으로 저장한다
	 */
	public record NaverSearch(@DefaultValue("GOODS") ProductType type, @DefaultValue List<String> queries,
			@DefaultValue List<String> brands, @DefaultValue List<String> malls,
			@DefaultValue List<String> excludeWorks, @DefaultValue("true") boolean classifyByTitle) {
	}

	/**
	 * @param maxBrands 수집할 작품(브랜드) 수 상한. 0이면 전부
	 * @param categories 브랜드 목록에 안 잡히는 상품을 위해 추가로 수집할 분류
	 */
	public record Animate(@DefaultValue("true") boolean enabled, @DefaultValue("animate-kr") String id,
			@DefaultValue("애니메이트 코리아") String name,
			@DefaultValue("https://www.animate-onlineshop.co.kr") String baseUrl, @DefaultValue("0") int maxBrands,
			@DefaultValue("3") int maxPagesPerBrand, @DefaultValue List<String> excludeBrands,
			@DefaultValue List<AnimateCategory> categories) {
	}

	/**
	 * 브랜드(작품) 목록과 별개로 수집할 상품 분류 (음악, Blu-ray 등). 작품은 상품명으로 맞춘다.
	 *
	 * @param code 고도몰 cateCd
	 * @param type 상품명 표기에서 종류를 못 읽었을 때의 기본 종류
	 */
	public record AnimateCategory(String code, @DefaultValue("GOODS") ProductType type) {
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
	 * @param requireWork true면 아는 작품과 맞는 상품만 저장한다. 일반 음반몰의 넓은 카테고리에 쓴다
	 */
	public record Category(String path, ProductType type, String work, @DefaultValue("false") boolean requireWork) {
	}
}
