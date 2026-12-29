package world.subculture.api.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import world.subculture.api.DbCleaner;
import world.subculture.api.crawl.CrawledProduct;

@SpringBootTest
@ActiveProfiles("test")
class WorkCleanupTest {

	@Autowired
	WorkCleanup cleanup;

	@Autowired
	CatalogIngestService ingest;

	@Autowired
	WorkRepository works;

	@Autowired
	ProductRepository products;

	@Autowired
	DbCleaner db;

	@BeforeEach
	void clear() {
		db.clear();
	}

	@Test
	void makerNeverBecomesWork() {
		ingest.ingest("shop", item("1", "봇치 더 록! 캔뱃지", "봇치 더 록!"));
		ingest.ingest("shop", item("2", "봇치 더 록! 고토 히토리 스케일", "굿스마일 계열"));

		assertThat(works.findAll()).extracting(Work::getTitle).containsExactly("봇치 더 록!");
		assertThat(workOf("2")).isEqualTo("봇치 더 록!");
	}

	@Test
	void removesMakerWorksAndMergesAliases() {
		// 설정에 이름을 추가하기 전에 만들어진 작품들.
		Work maker = saved("굿스마일 계열");
		Work spy = saved("SPY×FAMILY");
		Work spyKo = saved("스파이 패밀리");
		spyKo.editGenre(WorkGenre.ANIME);
		works.save(spyKo);
		Work oldName = saved("윈드브레이커");
		ingest.ingest("shop", item("1", "스파이 패밀리 아냐 스케일", null));
		ingest.ingest("shop", item("2", "이름 모를 피규어", null));
		ingest.ingest("shop", item("3", "사쿠라 하루카", null));
		attach("1", maker);
		attach("2", spyKo);
		attach("3", oldName);

		cleanup.run();

		assertThat(works.findAll()).extracting(Work::getTitle).containsExactlyInAnyOrder("SPY×FAMILY", "WIND BREAKER");
		assertThat(workOf("1")).isEqualTo("SPY×FAMILY");
		assertThat(workOf("2")).isEqualTo("SPY×FAMILY");
		assertThat(workOf("3")).isEqualTo("WIND BREAKER");
		Work merged = works.findById(spy.getId()).orElseThrow();
		assertThat(merged.getProductCount()).isEqualTo(2);
		assertThat(merged.getGenre()).isEqualTo(WorkGenre.ANIME);
	}

	private Work saved(String title) {
		return works.save(new Work(title, TextKeys.normalize(title)));
	}

	private void attach(String externalId, Work work) {
		Product product = products.findBySourceAndExternalId("shop", externalId).orElseThrow();
		product.setWork(work);
		products.save(product);
	}

	private String workOf(String externalId) {
		Long id = products.findBySourceAndExternalId("shop", externalId).orElseThrow().getId();
		return products.findWithWorkById(id).orElseThrow().getWork().getTitle();
	}

	private static CrawledProduct item(String id, String title, String work) {
		return new CrawledProduct(id, title, ProductType.FIGURE, null, 10000, null, "https://shop/" + id, work);
	}
}
