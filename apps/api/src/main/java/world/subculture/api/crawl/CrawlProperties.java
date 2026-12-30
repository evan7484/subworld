package world.subculture.api.crawl;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import world.subculture.api.catalog.ProductType;

@ConfigurationProperties("crawler")
public record CrawlProperties(@DefaultValue("SubworldBot/0.1") String userAgent,
		@DefaultValue("1500") long delayMs, @DefaultValue("20000") int timeoutMs,
		@DefaultValue("false") boolean runOnStartup, @DefaultValue("0 0 4 * * *") String cron,
		@DefaultValue("") String adminToken, @DefaultValue Animate animate, @DefaultValue List<Cafe24Shop> cafe24,
		@DefaultValue FigureFarm figurefarm, @DefaultValue Laftel laftel) {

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
	 * @param workCategorySelector "작품별 카테고리" 링크를 고르는 CSS 선택자. 링크 텍스트가 작품명이 된다
	 * @param extraCategorySelector 같은 페이지에서 작품이 아닌 분류(제조사별) 링크를 고르는 선택자. 작품별 분류에 없던 상품만
	 * 받고, 작품은 상품명으로 맞춘다
	 * @param workCategoryPage 작품별 카테고리 메뉴가 있는 페이지 경로
	 * @param workTitlePattern 상품명 앞부분에서 작품명을 뽑는 정규식(그룹 1이 작품명). 일치한 앞부분은 상품명에서 뗀다
	 * @param workMenus 작품별 메뉴가 여러 페이지에 나뉘어 있을 때 (피규어용, 굿즈용)
	 * @param excludeTitlePattern 상품명이 이 정규식과 맞으면 받지 않는다
	 * @param maxWorkCategories 작품별 카테고리 수집 상한. 0이면 전부
	 * @param marksSoldOut 품절된 상품마다 품절 아이콘을 붙이는 쇼핑몰인지
	 * @param categories 작품과 무관하게 고정으로 수집할 카테고리
	 * @param gachaPacking 가챠 상품명에 구성이 적혀 있지 않을 때의 구성 ("랜덤 1개"). 알 수 없으면 null
	 */
	public record Cafe24Shop(String id, String name, String baseUrl, @DefaultValue("true") boolean enabled,
			@DefaultValue("ETC") ProductType defaultType, String workCategorySelector,
			String extraCategorySelector,
			@DefaultValue("/") String workCategoryPage, String workTitlePattern,
			@DefaultValue List<String> excludeWorks, @DefaultValue("0") int maxWorkCategories,
			@DefaultValue("3") int maxPagesPerCategory, @DefaultValue List<Category> categories, String gachaPacking,
			@DefaultValue List<WorkMenu> workMenus, String excludeTitlePattern,
			@DefaultValue("false") boolean marksSoldOut) {
	}

	/** @param type 이 메뉴에 걸린 상품의 기본 종류. null이면 쇼핑몰 기본값 */
	public record WorkMenu(String page, String selector, ProductType type) {
	}

	/** @param maxPerRun 한 번에 읽을 상품 페이지 수. 0이면 전부 */
	public record Laftel(@DefaultValue("false") boolean enabled, @DefaultValue("laftel-store") String id,
			@DefaultValue("라프텔 스토어") String name, @DefaultValue("https://store.laftel.net") String baseUrl,
			@DefaultValue("600") int maxPerRun) {
	}

	/**
	 * 피규어팜 (WISA 플랫폼). 초성별 색인 페이지에 작품 목록이 있고, 작품마다 상품 목록이 있다.
	 *
	 * @param indexPaths 작품 목록이 실린 초성별 색인 페이지 경로
	 * @param excludeWorkPattern 작품이 아닌 분류("ㄱ : 기타상품")를 거르는 정규식
	 * @param maxWorks 수집할 작품 수 상한. 0이면 전부
	 */
	public record FigureFarm(@DefaultValue("false") boolean enabled, @DefaultValue("figurefarm") String id,
			@DefaultValue("피규어팜") String name, @DefaultValue("https://www.figurefarm.net") String baseUrl,
			@DefaultValue List<String> indexPaths, @DefaultValue("기타상품") String excludeWorkPattern,
			@DefaultValue("0") int maxWorks, @DefaultValue("3") int maxPagesPerWork) {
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
