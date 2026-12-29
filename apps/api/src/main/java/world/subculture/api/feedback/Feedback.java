package world.subculture.api.feedback;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

/** 방문자가 보낸 버그 제보, 건의, 상품 신고. 누가 보냈는지는 남기지 않는다. */
@Entity
@Table(name = "feedback", indexes = @Index(name = "idx_feedback_done", columnList = "done, id"))
public class Feedback {

	public static final int MAX_MESSAGE = 1000;

	public enum Kind {

		BUG, SUGGESTION, PRODUCT

	}

	/** 상품의 무엇이 이상한지. */
	public enum Reason {

		PRICE, SOLD_OUT, LINK, IMAGE, WORK, INAPPROPRIATE, OTHER

	}

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private Kind kind;

	/** 상품 신고일 때만 있다. */
	@Enumerated(EnumType.STRING)
	@Column(length = 20)
	private Reason reason;

	@Column(name = "product_id")
	private Long productId;

	/** 신고할 때의 상품명. 상품이 나중에 사라져도 무엇이었는지 알 수 있게 둔다. */
	@Column(name = "product_title", length = 500)
	private String productTitle;

	@Column(length = MAX_MESSAGE)
	private String message;

	/** 제보한 화면의 주소 ("/search?q=미쿠") */
	@Column(length = 300)
	private String page;

	/** 버그를 다시 일으켜 보는 데 쓰는 브라우저 이름과 버전. 버그 제보일 때만 있다. */
	@Column(length = 300)
	private String browser;

	@Column(nullable = false)
	private boolean done;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	protected Feedback() {
	}

	public Feedback(Kind kind, Reason reason, Long productId, String productTitle, String message, String page,
			String browser, Instant now) {
		this.kind = kind;
		this.reason = reason;
		this.productId = productId;
		this.productTitle = productTitle;
		this.message = message;
		this.page = page;
		this.browser = browser;
		this.createdAt = now;
	}

	public void setDone(boolean done) {
		this.done = done;
	}

	public Long getId() {
		return id;
	}

	public Kind getKind() {
		return kind;
	}

	public Reason getReason() {
		return reason;
	}

	public Long getProductId() {
		return productId;
	}

	public String getProductTitle() {
		return productTitle;
	}

	public String getMessage() {
		return message;
	}

	public String getPage() {
		return page;
	}

	public String getBrowser() {
		return browser;
	}

	public boolean isDone() {
		return done;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
