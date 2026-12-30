package world.subculture.api.web;

import java.time.Instant;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import world.subculture.api.view.ViewCounter;

/** 상품 조회수. 웹 서버만 부른다. */
@RestController
@RequestMapping("/api/internal/products")
public class ViewController {

	private final ViewCounter counter;

	private final InternalGuard guard;

	public ViewController(ViewCounter counter, InternalGuard guard) {
		this.counter = counter;
		this.guard = guard;
	}

	@ModelAttribute
	void authorize(@RequestHeader(name = "X-Internal-Token", required = false) String token) {
		guard.authorize(token);
	}

	/** @param client 본 사람을 가르는 값. 하루에 한 번만 세는 데 쓰고 저장하지 않는다 */
	public record View(String client) {
	}

	@PostMapping("/{id}/view")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void view(@PathVariable long id, @RequestBody View body) {
		if (body.client() == null || body.client().isBlank() || body.client().length() > 100) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
		}
		counter.count(id, body.client(), Instant.now());
	}
}
