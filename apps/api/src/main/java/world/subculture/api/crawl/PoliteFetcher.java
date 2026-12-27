package world.subculture.api.crawl;

import java.io.IOException;
import java.net.URI;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 모든 크롤러가 거치는 HTTP 창구. robots.txt를 지키고, 호스트별로 요청 간격을 둔다.
 * 크롤러는 Jsoup을 직접 호출하지 말고 반드시 이 클래스를 쓴다.
 */
@Component
public class PoliteFetcher {

	private static final Logger log = LoggerFactory.getLogger(PoliteFetcher.class);

	private final CrawlProperties properties;

	private final Map<String, RobotsRules> robotsByHost = new ConcurrentHashMap<>();

	private final Map<String, Long> lastRequestAt = new ConcurrentHashMap<>();

	public PoliteFetcher(CrawlProperties properties) {
		this.properties = properties;
	}

	/**
	 * @throws RobotsDisallowedException robots.txt가 이 경로를 금지한 경우
	 */
	public Document get(String url) throws IOException {
		URI uri = URI.create(url);
		String origin = uri.getScheme() + "://" + uri.getAuthority();
		RobotsRules robots = robotsByHost.computeIfAbsent(origin, this::loadRobots);
		if (robots == null) {
			// 규칙을 모르면 읽지 않는다. 일시적인 장애일 수 있으니 기억하지 않고 다음 요청 때 다시 확인한다.
			throw new IOException("robots.txt를 확인하지 못해 읽지 않음: " + url);
		}
		String pathAndQuery = uri.getRawPath() + (uri.getRawQuery() != null ? "?" + uri.getRawQuery() : "");
		if (!robots.isAllowed(pathAndQuery)) {
			throw new RobotsDisallowedException(url);
		}
		long delay = Math.max(properties.delayMs(), robots.crawlDelayMs() != null ? robots.crawlDelayMs() : 0);
		throttle(origin, delay);
		return connect(url).get();
	}

	/** @return 규칙을 확인하지 못했으면 null */
	private RobotsRules loadRobots(String origin) {
		try {
			Connection.Response response = connect(origin + "/robots.txt").ignoreContentType(true)
				.ignoreHttpErrors(true)
				.execute();
			lastRequestAt.put(origin, System.currentTimeMillis());
			if (response.statusCode() >= 500) {
				// 서버 오류로 규칙을 알 수 없으면 수집하지 않는다.
				log.warn("robots.txt {} 응답 {} - 이번 요청은 건너뜀", origin, response.statusCode());
				return null;
			}
			if (response.statusCode() >= 400) {
				return RobotsRules.allowAll();
			}
			return RobotsRules.parse(response.body(), userAgentToken());
		}
		catch (IOException e) {
			log.warn("robots.txt {} 조회 실패 - 이번 요청은 건너뜀: {}", origin, e.toString());
			return null;
		}
	}

	private Connection connect(String url) {
		return Jsoup.connect(url)
			.userAgent(properties.userAgent())
			.timeout(properties.timeoutMs())
			.header("Accept-Language", "ko-KR,ko;q=0.9,ja;q=0.7,en;q=0.5")
			.maxBodySize(8 * 1024 * 1024);
	}

	private String userAgentToken() {
		String ua = properties.userAgent();
		int slash = ua.indexOf('/');
		return slash > 0 ? ua.substring(0, slash) : ua;
	}

	private void throttle(String origin, long delayMs) {
		synchronized (origin.intern()) {
			long wait = lastRequestAt.getOrDefault(origin, 0L) + delayMs - System.currentTimeMillis();
			if (wait > 0) {
				try {
					Thread.sleep(wait);
				}
				catch (InterruptedException e) {
					Thread.currentThread().interrupt();
					throw new IllegalStateException("크롤링이 중단됨", e);
				}
			}
			lastRequestAt.put(origin, System.currentTimeMillis());
		}
	}

	public static class RobotsDisallowedException extends IOException {

		public RobotsDisallowedException(String url) {
			super("robots.txt가 금지한 경로: " + url);
		}
	}
}
