package world.subculture.api.push;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** 알림을 켠 브라우저 하나. 계정과 잇지 않는다. */
@Entity
@Table(name = "push_subscription",
		uniqueConstraints = @UniqueConstraint(name = "uk_push_endpoint", columnNames = "endpoint"))
public class PushSubscription {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	/** 브라우저 회사의 푸시 서버 주소 */
	@Column(nullable = false, length = 1000)
	private String endpoint;

	/** 알림 내용을 이 브라우저만 풀 수 있게 잠그는 키 */
	@Column(nullable = false, length = 120)
	private String p256dh;

	@Column(nullable = false, length = 60)
	private String auth;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	protected PushSubscription() {
	}

	public PushSubscription(String endpoint, Instant now) {
		this.endpoint = endpoint;
		this.createdAt = now;
	}

	public void setKeys(String p256dh, String auth) {
		this.p256dh = p256dh;
		this.auth = auth;
	}

	public Long getId() {
		return id;
	}

	public String getEndpoint() {
		return endpoint;
	}

	public String getP256dh() {
		return p256dh;
	}

	public String getAuth() {
		return auth;
	}
}
