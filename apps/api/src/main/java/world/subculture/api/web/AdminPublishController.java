package world.subculture.api.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import world.subculture.api.publish.PublishRunner;

/** 공개 서버 반영을 수집과 상관없이 지금 한 번 돌린다. */
@RestController
@RequestMapping("/api/admin/publish")
public class AdminPublishController {

	private final PublishRunner publish;

	private final AdminGuard admin;

	public AdminPublishController(PublishRunner publish, AdminGuard admin) {
		this.publish = publish;
		this.admin = admin;
	}

	@PostMapping
	public ResponseEntity<PublishRunner.Status> start(
			@RequestHeader(name = "X-Admin-Token", required = false) String token) {
		admin.authorize(token);
		if (!publish.enabled()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "publish.url이 설정되지 않음");
		}
		return ResponseEntity.status(publish.start() ? HttpStatus.ACCEPTED : HttpStatus.CONFLICT)
			.body(publish.status());
	}

	@GetMapping
	public PublishRunner.Status status(@RequestHeader(name = "X-Admin-Token", required = false) String token) {
		admin.authorize(token);
		return publish.status();
	}
}
