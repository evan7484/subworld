package world.subculture.api.web;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/** 웹 서버만 부르는 내부 API의 공통 검사: X-Internal-Token 헤더가 internal.api-token과 같아야 한다. */
@Component
public class InternalGuard {

	private final String expected;

	public InternalGuard(@Value("${internal.api-token:}") String expected) {
		this.expected = expected;
	}

	public void authorize(String token) {
		if (expected == null || expected.isBlank()) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "내부 API가 비활성화됨 (internal.api-token 미설정)");
		}
		if (token == null || !MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
				token.getBytes(StandardCharsets.UTF_8))) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
		}
	}
}
