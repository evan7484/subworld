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
		String pathAndQuery = uri.getRawPath() + (uri.getRawQuery() != null ? "?" + uri.getRawQuery() : "");
		if (!robots.isAllowed(pathAndQuery)) {
			throw new RobotsDisallowedException(url);
		}
		long delay = Math.max(properties.delayMs(), robots.crawlDelayMs() != null ? robots.crawlDelayMs() : 0);
		throttle(origin, delay);
		return connect(url).get();
	}

	/**
	 * 키를 발급받아 쓰는 공식 API 호출. robots.txt는 크롤러용 규칙이라 적용하지 않고, 호출 간격만 둔다.
	 *
	 * @return 응답 본문 (HTTP 오류 응답의 본문 포함)
	 * @throws IOException 연결 실패
	 */
	public String getApi(String url, Map<String, String> headers) throws IOException {
		URI uri = URI.create(url);
		throttle(uri.getScheme() + "://" + uri.getAuthority(), properties.apiDelayMs());
		// 오류도 JSON 본문으로 오므로 상태 코드로 끊지 않고 본문을 돌려줘 파서가 오류 내용을 읽게 한다.
		return connect(url).headers(headers).ignoreContentType(true).ignoreHttpErrors(true).execute().body();
	}

	private RobotsRules loadRobots(String origin) {
		try {
			Connection.Response response = connect(origin + "/robots.txt").ignoreContentType(true)
				.ignoreHttpErrors(true)
				.execute();
			lastRequestAt.put(origin, System.currentTimeMillis());
			if (response.statusCode() >= 500) {
				// 서버 오류로 규칙을 알 수 없으면 수집하지 않는다.
				log.warn("robots.txt {} 응답 {} - 이 호스트는 건너뜀", origin, response.statusCode());
				return RobotsRules.parse("User-agent: *\nDisallow: /", userAgentToken());
			}
			if (response.statusCode() >= 400) {
				return RobotsRules.allowAll();
			}
			return RobotsRules.parse(response.body(), userAgentToken());
		}
		catch (IOException e) {
			log.warn("robots.txt {} 조회 실패 - 이 호스트는 건너뜀: {}", origin, e.toString());
			return RobotsRules.parse("User-agent: *\nDisallow: /", userAgentToken());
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
