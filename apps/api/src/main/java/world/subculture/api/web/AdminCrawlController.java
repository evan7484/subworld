package world.subculture.api.web;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import world.subculture.api.crawl.CrawlProperties;
import world.subculture.api.crawl.CrawlRun;
import world.subculture.api.crawl.CrawlRunRepository;
import world.subculture.api.crawl.CrawlService;

/** 크롤링 수동 실행·이력 조회. X-Admin-Token 헤더가 crawler.admin-token과 같아야 한다. */
@RestController
@RequestMapping("/api/admin/crawl")
public class AdminCrawlController {

	private final CrawlService crawlService;

	private final CrawlRunRepository runs;

	private final CrawlProperties properties;

	public AdminCrawlController(CrawlService crawlService, CrawlRunRepository runs, CrawlProperties properties) {
		this.crawlService = crawlService;
		this.runs = runs;
		this.properties = properties;
	}

	@PostMapping
	public ResponseEntity<Map<String, Object>> start(
			@RequestHeader(name = "X-Admin-Token", required = false) String token,
			@RequestParam(required = false) String source) {
		authorize(token);
		boolean started;
		try {
			started = crawlService.start(source);
		}
		catch (IllegalArgumentException e) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
		}
		return ResponseEntity.status(started ? HttpStatus.ACCEPTED : HttpStatus.CONFLICT)
			.body(Map.of("started", started, "running", true));
	}

	@GetMapping("/runs")
	public Map<String, Object> runs(@RequestHeader(name = "X-Admin-Token", required = false) String token) {
		authorize(token);
		List<CrawlRun> recent = runs.findTop30ByOrderByIdDesc();
		return Map.of("running", crawlService.isRunning(), "runs", recent);
	}

	private void authorize(String token) {
		String expected = properties.adminToken();
		if (expected == null || expected.isBlank()) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "관리자 API가 비활성화됨 (crawler.admin-token 미설정)");
		}
		if (token == null || !MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
				token.getBytes(StandardCharsets.UTF_8))) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
		}
	}
}
