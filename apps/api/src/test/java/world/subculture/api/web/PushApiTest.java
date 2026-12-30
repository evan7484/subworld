package world.subculture.api.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.YearMonth;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import world.subculture.api.DbCleaner;
import world.subculture.api.catalog.CatalogIngestService;
import world.subculture.api.catalog.ProductRepository;
import world.subculture.api.catalog.ProductType;
import world.subculture.api.crawl.CrawledProduct;
import world.subculture.api.figure.FigureLinker;
import world.subculture.api.push.PushService;
import world.subculture.api.push.PushSubscriptionRepository;
import world.subculture.api.push.PushWatchRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PushApiTest {

	private static final String BASE = "/api/internal/push";

	private static final String ENDPOINT = "https://fcm.googleapis.com/fcm/send/abc";

	@Autowired
	MockMvc mvc;

	@Autowired
	CatalogIngestService ingest;

	@Autowired
	FigureLinker linker;

	@Autowired
	ProductRepository products;

	@Autowired
	PushSubscriptionRepository subscriptions;

	@Autowired
	PushWatchRepository watches;

	@Autowired
	DbCleaner db;

	private String figure;

	@BeforeEach
	void seed() {
		db.clear();
		sell("a", "고토 히토리 1/7", 100000);
		linker.relink();
		figure = "f:" + products.findAll().getFirst().getFigure().getId();
	}

	private void sell(String id, String title, Integer price) {
		ingest.ingest("shop", new CrawledProduct(id, title, ProductType.FIGURE, null, price, null, "https://shop/" + id,
				"봇치 더 록!"));
	}

	private void sell(String id, String title, Integer price, Boolean soldOut) {
		ingest.ingest("shop", new CrawledProduct(id, title, ProductType.FIGURE, null, price, null, "https://shop/" + id,
				"봇치 더 록!").withSoldOut(soldOut));
	}

	private ResultActions call(String path, String body) throws Exception {
		return mvc.perform(post(BASE + path).header("X-Internal-Token", "test-internal")
			.contentType(MediaType.APPLICATION_JSON)
			.content(body));
	}

	private void watch(String key, boolean wish) throws Exception {
		subscribe(ENDPOINT, "[{\"key\":\"" + key + "\",\"wish\":" + wish + "}]").andExpect(status().isNoContent());
	}

	private ResultActions subscribe(String endpoint, String items) throws Exception {
		// 시험끼리 횟수 제한을 나눠 쓰지 않게 매번 다른 사람으로 보낸다.
		return subscribe("c" + System.nanoTime(), endpoint, items);
	}

	private ResultActions subscribeAs(String client, String endpoint) throws Exception {
		return subscribe(client, endpoint, "[]");
	}

	private ResultActions subscribe(String client, String endpoint, String items) throws Exception {
		return call("/subscribe", "{\"client\":\"" + client + "\",\"endpoint\":\"" + endpoint
				+ "\",\"p256dh\":\"BNcRdreALRFXTkOOUHK1EtK2wtaz5Ry4YfYCA_0QTpQ\",\"auth\":\"tBHItJI5svbpez7KI4CCXg\",\"items\":"
				+ items + "}");
	}

	private ResultActions claim() throws Exception {
		return call("/claim", "");
	}

	@Test
	void tellsAPriceDropOnce() throws Exception {
		watch(figure, true);
		claim().andExpect(jsonPath("$.deliveries.length()").value(0));

		sell("a", "고토 히토리 1/7", 98000);
		// 2%는 알리지 않되, 다음부터는 이 가격과 견준다.
		claim().andExpect(jsonPath("$.deliveries.length()").value(0));
		sell("a", "고토 히토리 1/7", 80000);
		claim().andExpect(jsonPath("$.deliveries[0].endpoint").value(ENDPOINT))
			.andExpect(jsonPath("$.deliveries[0].news[0].kind").value("PRICE"))
			.andExpect(jsonPath("$.deliveries[0].news[0].price").value(80000))
			.andExpect(jsonPath("$.deliveries[0].news[0].oldPrice").value(98000));
		claim().andExpect(jsonPath("$.deliveries.length()").value(0));

		sell("a", "고토 히토리 1/7", 120000);
		claim().andExpect(jsonPath("$.deliveries.length()").value(0));
	}

	@Test
	void tellsWhenSomethingGoesOnSale() throws Exception {
		sell("b", "이지치 니지카 1/7", null);
		linker.relink();
		String key = "f:" + products.findBySourceAndExternalId("shop", "b").orElseThrow().getFigure().getId();
		watch(key, true);
		claim().andExpect(jsonPath("$.deliveries.length()").value(0));

		sell("b", "이지치 니지카 1/7", 50000);
		claim().andExpect(jsonPath("$.deliveries[0].news[0].kind").value("ON_SALE"));
	}

	@Test
	void tellsARestockOnceEvenIfItKeepsFlipping() throws Exception {
		sell("a", "고토 히토리 1/7", 100000, true);
		watch(figure, true);
		claim().andExpect(jsonPath("$.deliveries.length()").value(0));

		sell("a", "고토 히토리 1/7", 100000, false);
		claim().andExpect(jsonPath("$.deliveries[0].news.length()").value(1))
			.andExpect(jsonPath("$.deliveries[0].news[0].kind").value("RESTOCK"))
			.andExpect(jsonPath("$.deliveries[0].news[0].price").value(100000));
		for (boolean soldOut : new boolean[] { true, false, true, false }) {
			sell("a", "고토 히토리 1/7", 100000, soldOut);
			claim().andExpect(jsonPath("$.deliveries.length()").value(0));
		}
	}

	@Test
	void doesNotCallTheCheapestShopComingBackAPriceDrop() throws Exception {
		sell("a2", "고토 히토리 1/7", 130000, false);
		linker.relink();
		watch(figure, true);
		for (Boolean soldOut : new Boolean[] { true, false, true, null }) {
			sell("a", "고토 히토리 1/7", 100000, soldOut);
			claim().andExpect(jsonPath("$.deliveries.length()").value(0));
		}
	}

	@Test
	void doesNotTellARestockWhenTheShopNeverSaid() throws Exception {
		watch(figure, true);
		sell("a", "고토 히토리 1/7", 100000, false);
		claim().andExpect(jsonPath("$.deliveries.length()").value(0));
	}

	@Test
	void tellsReleaseMonthOnceEvenForPreorders() throws Exception {
		YearMonth now = YearMonth.now(ZoneId.of("Asia/Seoul"));
		String label = "[예약][" + now.getYear() % 100 + "년 " + now.getMonthValue() + "월 발매] 야마다 료 1/7";
		sell("c", label, 90000);
		// 지난번 발매 때 올라온 상품이 섞여 있어도 이번 달 발매를 안다.
		sell("c2", "[26년 1월 발매] 야마다 료 1/7", 95000);
		linker.relink();
		String key = "f:" + products.findBySourceAndExternalId("shop", "c").orElseThrow().getFigure().getId();
		watch(key, false);
		sell("c", label, 50000);
		// 예약한 것은 값이 내려도 알리지 않고 발매만 알린다.
		claim().andExpect(jsonPath("$.deliveries[0].news.length()").value(1))
			.andExpect(jsonPath("$.deliveries[0].news[0].kind").value("RELEASE"));
		claim().andExpect(jsonPath("$.deliveries.length()").value(0));
	}

	@Test
	void keepsWhatIsWatchedInStepWithTheBrowser() throws Exception {
		watch(figure, true);
		sell("d", "이지치 니지카 1/7", 50000);
		linker.relink();
		String other = "f:" + products.findBySourceAndExternalId("shop", "d").orElseThrow().getFigure().getId();
		// 도감에 없는 것은 저장하지 않는다.
		subscribe(ENDPOINT, "[{\"key\":\"" + other + "\",\"wish\":true},{\"key\":\"n:99999\",\"wish\":true},{\"key\":\"f:987654321\",\"wish\":true},{\"key\":\"x:1\",\"wish\":true},{\"key\":\"f:1 or 1\",\"wish\":true}]")
			.andExpect(status().isNoContent());
		assertThat(subscriptions.count()).isEqualTo(1);
		assertThat(watches.findAll()).extracting(w -> w.getItemKey()).containsExactly(other);

		call("/unsubscribe", "{\"endpoint\":\"" + ENDPOINT + "\"}").andExpect(status().isNoContent());
		assertThat(subscriptions.count()).isZero();
		assertThat(watches.count()).isZero();
	}

	@Test
	void forgetsBrowsersThatAreGone() throws Exception {
		watch(figure, true);
		call("/gone", "[" + subscriptions.findAll().getFirst().getId() + "]").andExpect(status().isNoContent());
		assertThat(watches.count()).isZero();
	}

	@Test
	void sendsOnlyToPushServers() throws Exception {
		for (String bad : new String[] { "https://evil.example/x", "http://fcm.googleapis.com/x",
				"https://fcm.googleapis.com.evil.example/x", "https://fcm.googleapis.com@evil.example/x",
				"https://169.254.169.254/latest", "https://fcm.googleapis.com:8080/x", "https://evilpush.apple.com/x" }) {
			subscribe(bad, "[]").andExpect(status().isBadRequest());
		}
		assertThat(PushService.isPushEndpoint("https://web.push.apple.com/abc")).isTrue();
		assertThat(PushService.isPushEndpoint("https://updates.push.services.mozilla.com/wpush/v2/abc")).isTrue();
		assertThat(PushService.isPushEndpoint("https://wns2-par02p.notify.windows.com/w/?token=abc")).isTrue();
	}

	@Test
	void stopsOnePersonFromAddingManyBrowsers() throws Exception {
		for (int i = 0; i < 5; i++) {
			subscribeAs("flood", ENDPOINT + i).andExpect(status().isNoContent());
		}
		subscribeAs("flood", ENDPOINT + 5).andExpect(status().isTooManyRequests());
		// 이미 켠 브라우저는 계속 고칠 수 있고, 다른 사람도 켤 수 있다.
		subscribeAs("flood", ENDPOINT + 0).andExpect(status().isNoContent());
		subscribeAs("someone", ENDPOINT + 5).andExpect(status().isNoContent());
	}

	@Test
	void needsInternalToken() throws Exception {
		mvc.perform(post(BASE + "/claim")).andExpect(status().isUnauthorized());
	}
}
