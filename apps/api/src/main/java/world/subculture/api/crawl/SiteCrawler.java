package world.subculture.api.crawl;

import java.util.function.Consumer;

/** 쇼핑몰 하나를 수집하는 크롤러. 새 쇼핑몰은 이 인터페이스를 구현해 {@link CrawlerRegistry}에 등록한다. */
public interface SiteCrawler {

	/** 상품의 source 컬럼에 저장되는 고정 ID. */
	String id();

	/** 화면에 보여줄 쇼핑몰 이름. */
	String displayName();

	/** 상품을 찾을 때마다 sink로 넘긴다. 일부 페이지가 실패해도 가능한 만큼 계속 수집한다. */
	void crawl(Consumer<CrawledProduct> sink);
}
