package world.subculture.api.web;

import java.time.Instant;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import world.subculture.api.feedback.SubmitLimiter;
import world.subculture.api.push.PushService;

/** 웹 푸시 구독과 보낼 소식. 웹 서버만 부른다. */
@RestController
@RequestMapping("/api/internal/push")
public class PushController {

	private final PushService push;

	private final InternalGuard guard;

	/** 찜을 고칠 때마다 부르므로 제보보다 넉넉하게 준다. */
	private final SubmitLimiter limiter = new SubmitLimiter(60, 20_000);

	/** 처음 보는 브라우저: 한 사람이 10분에 5개, 모두 합쳐 하루 300개. */
	private final SubmitLimiter newcomers = new SubmitLimiter(5, 300);

	public PushController(PushService push, InternalGuard guard) {
		this.push = push;
		this.guard = guard;
	}

	@ModelAttribute
	void authorize(@RequestHeader(name = "X-Internal-Token", required = false) String token) {
		guard.authorize(token);
	}

	/** @param client 보낸 사람을 가르는 값. 횟수를 셀 때만 쓰고 저장하지 않는다 */
	public record Subscribe(String endpoint, String p256dh, String auth, List<PushService.Item> items, String client) {
	}

	public record Unsubscribe(String endpoint) {
	}

	@PostMapping("/subscribe")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void subscribe(@RequestBody Subscribe body) {
		if (body.items() == null || body.client() == null || body.client().isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
		}
		Instant now = Instant.now();
		if (!limiter.allow(body.client(), now)
				|| (PushService.isPushEndpoint(body.endpoint()) && !push.knows(body.endpoint())
						&& !newcomers.allow(body.client(), now))) {
			throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS);
		}
		try {
			push.subscribe(body.endpoint(), body.p256dh(), body.auth(), body.items());
		}
		catch (IllegalArgumentException e) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
		}
	}

	@PostMapping("/unsubscribe")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void unsubscribe(@RequestBody Unsubscribe body) {
		push.unsubscribe(body.endpoint());
	}

	/** 새 소식을 꺼낸다. 꺼낸 소식은 다시 나오지 않는다. */
	@PostMapping("/claim")
	public PushService.Batch claim(@RequestParam(defaultValue = "0") long after) {
		return push.claim(after);
	}

	/** 더는 받지 않는 구독을 지운다. */
	@PostMapping("/gone")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void gone(@RequestBody List<Long> ids) {
		push.remove(ids);
	}
}
