package world.subculture.api.web;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import world.subculture.api.crawl.CrawlProperties;

/** 관리자 API 공통 검사: X-Admin-Token 헤더가 crawler.admin-token과 같아야 한다. */
@Component
public class AdminGuard {

	private final CrawlProperties properties;

	public AdminGuard(CrawlProperties properties) {
		this.properties = properties;
	}

	public void authorize(String token) {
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
