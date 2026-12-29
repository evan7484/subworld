package world.subculture.api.crawl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import com.sun.net.httpserver.HttpServer;

import org.jsoup.HttpStatusException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

class PoliteFetcherTest {

	private HttpServer server;

	private final CountDownLatch stopped = new CountDownLatch(1);

	private final AtomicInteger requests = new AtomicInteger();

	/** 이 횟수만큼은 본문을 보내다 말고 멈춘다. */
	private int stalls;

	private String base;

	private PoliteFetcher fetcher;

	@BeforeEach
	void start() throws IOException {
		server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.setExecutor(Executors.newCachedThreadPool());
		server.createContext("/robots.txt", exchange -> {
			exchange.sendResponseHeaders(404, -1);
			exchange.close();
		});
		server.createContext("/gone", exchange -> {
			requests.incrementAndGet();
			exchange.sendResponseHeaders(404, -1);
			exchange.close();
		});
		server.createContext("/page", exchange -> {
			byte[] body = "<title>상품</title>".getBytes(StandardCharsets.UTF_8);
			boolean stall = requests.incrementAndGet() <= stalls;
			exchange.getResponseHeaders().add("Content-Type", "text/html; charset=utf-8");
			exchange.sendResponseHeaders(200, stall ? body.length + 1000 : body.length);
			exchange.getResponseBody().write(body);
			exchange.getResponseBody().flush();
			if (stall) {
				try {
					stopped.await();
				}
				catch (InterruptedException e) {
					Thread.currentThread().interrupt();
				}
			}
			exchange.close();
		});
		server.start();
		base = "http://127.0.0.1:" + server.getAddress().getPort();
		fetcher = new PoliteFetcher(new CrawlProperties("SubworldBot/0.1", 0, 500, false, "-", "", null, List.of(), null,
				null), List.of(Duration.ofMillis(10), Duration.ofMillis(10)));
	}

	@AfterEach
	void stop() {
		stopped.countDown();
		server.stop(0);
	}

	@Test
	@Timeout(10)
	void retriesWhenTheConnectionDiesInTheMiddleOfAPage() throws IOException {
		stalls = 1;
		assertThat(fetcher.get(base + "/page").title()).isEqualTo("상품");
		assertThat(requests).hasValue(2);
	}

	@Test
	@Timeout(10)
	void givesUpInsteadOfWaitingForever() {
		stalls = 99;
		assertThatThrownBy(() -> fetcher.get(base + "/page")).isInstanceOf(IOException.class);
		assertThat(requests).hasValue(3);
	}

	@Test
	void doesNotRetryMissingPages() {
		assertThatThrownBy(() -> fetcher.get(base + "/gone")).isInstanceOf(HttpStatusException.class);
		assertThat(requests).hasValue(1);
	}
}
