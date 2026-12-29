package world.subculture.api.web;

import java.time.Instant;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import world.subculture.api.catalog.Product;
import world.subculture.api.catalog.ProductRepository;
import world.subculture.api.feedback.Feedback;
import world.subculture.api.feedback.FeedbackRepository;
import world.subculture.api.feedback.SubmitLimiter;

/** 버그 제보, 건의, 상품 신고. 웹 서버만 부른다. 목록과 처리는 웹이 관리자인지 확인한 뒤에 부른다. */
@RestController
@RequestMapping("/api/internal/feedback")
public class FeedbackController {

	private static final int PAGE_SIZE = 30;

	private final FeedbackRepository feedback;

	private final ProductRepository products;

	private final SubmitLimiter limiter;

	private final InternalGuard guard;

	public FeedbackController(FeedbackRepository feedback, ProductRepository products, SubmitLimiter limiter,
			InternalGuard guard) {
		this.feedback = feedback;
		this.products = products;
		this.limiter = limiter;
		this.guard = guard;
	}

	@ModelAttribute
	void authorize(@RequestHeader(name = "X-Internal-Token", required = false) String token) {
		guard.authorize(token);
	}

	/** @param client 보낸 사람을 가르는 값. 횟수를 셀 때만 쓰고 저장하지 않는다 */
	public record Submit(Feedback.Kind kind, Feedback.Reason reason, Long productId, String message, String page,
			String browser, String client) {
	}

	public record Item(Long id, Feedback.Kind kind, Feedback.Reason reason, Long productId, String productTitle,
			String message, String page, String browser, boolean done, Instant createdAt) {

		static Item of(Feedback f) {
			return new Item(f.getId(), f.getKind(), f.getReason(), f.getProductId(), f.getProductTitle(),
					f.getMessage(), f.getPage(), f.getBrowser(), f.isDone(), f.getCreatedAt());
		}
	}

	public record Done(boolean done) {
	}

	@PostMapping
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Transactional
	public void submit(@RequestBody Submit body) {
		boolean report = body.kind() == Feedback.Kind.PRODUCT;
		String message = clip(body.message(), Feedback.MAX_MESSAGE);
		boolean needsMessage = !report || body.reason() == Feedback.Reason.OTHER;
		if (body.kind() == null || body.client() == null || body.client().isBlank()
				|| (report && (body.reason() == null || body.productId() == null))
				|| (needsMessage && message == null)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
		}
		Product product = !report ? null
				: products.findById(body.productId())
					.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
		Instant now = Instant.now();
		if (!limiter.allow(body.client(), now)) {
			throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS);
		}
		// 덧붙인 말이 없는 같은 신고가 이미 있으면 하나로 충분하다.
		if (report && message == null && feedback
			.existsByDoneFalseAndProductIdAndReasonAndMessageIsNull(body.productId(), body.reason())) {
			return;
		}
		feedback.save(new Feedback(body.kind(), report ? body.reason() : null, report ? body.productId() : null,
				report ? product.getTitle() : null, message, clip(body.page(), 300),
				body.kind() == Feedback.Kind.BUG ? clip(body.browser(), 300) : null, now));
	}

	@GetMapping
	public PageResponse<Item> list(@RequestParam(defaultValue = "false") boolean done,
			@RequestParam(defaultValue = "1") int page) {
		return PageResponse.of(feedback.findByDone(done,
				PageRequest.of(Math.max(page, 1) - 1, PAGE_SIZE, Sort.by(Sort.Order.desc("id")))), Item::of);
	}

	@PutMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Transactional
	public void setDone(@PathVariable Long id, @RequestBody Done body) {
		feedback.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)).setDone(body.done());
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Transactional
	public void delete(@PathVariable Long id) {
		feedback.deleteById(id);
	}

	private static String clip(String value, int max) {
		if (value == null || value.isBlank()) {
			return null;
		}
		String text = value.strip();
		return text.length() > max ? text.substring(0, max) : text;
	}
}
