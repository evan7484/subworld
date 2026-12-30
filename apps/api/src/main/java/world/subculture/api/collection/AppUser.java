package world.subculture.api.collection;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** 소셜 로그인으로 들어온 사용자. 로그인 제공자의 식별자와 별명만 저장하고 이메일 등은 받지 않는다. */
@Entity
@Table(name = "app_user",
		uniqueConstraints = @UniqueConstraint(name = "uk_app_user_provider", columnNames = { "provider", "provider_id" }))
public class AppUser {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	/** "kakao", "google" */
	@Column(nullable = false, length = 20)
	private String provider;

	@Column(name = "provider_id", nullable = false, length = 100)
	private String providerId;

	@Column(length = 100)
	private String nickname;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	protected AppUser() {
	}

	public AppUser(String provider, String providerId, Instant now) {
		this.provider = provider;
		this.providerId = providerId;
		this.createdAt = now;
	}

	public void setNickname(String nickname) {
		this.nickname = nickname;
	}

	public Long getId() {
		return id;
	}

	public String getProvider() {
		return provider;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public String getNickname() {
		return nickname;
	}
}
