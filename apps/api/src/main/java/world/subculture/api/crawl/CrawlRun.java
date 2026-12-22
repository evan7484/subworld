package world.subculture.api.crawl;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** 크롤러 실행 이력 한 건. */
@Entity
@Table(name = "crawl_run")
public class CrawlRun {

	public enum Status {
		RUNNING, SUCCEEDED, FAILED
	}

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 50)
	private String source;

	@Column(nullable = false, length = 20)
	private String status;

	@Column(name = "started_at", nullable = false)
	private Instant startedAt;

	@Column(name = "finished_at")
	private Instant finishedAt;

	@Column(name = "item_count", nullable = false)
	private int itemCount;

	@Column(length = 1000)
	private String error;

	protected CrawlRun() {
	}

	public CrawlRun(String source) {
		this.source = source;
		this.status = Status.RUNNING.name();
		this.startedAt = Instant.now();
	}

	public void finish(Status status, int itemCount, String error) {
		this.status = status.name();
		this.itemCount = itemCount;
		this.error = error != null && error.length() > 1000 ? error.substring(0, 1000) : error;
		this.finishedAt = Instant.now();
	}

	public Long getId() {
		return id;
	}

	public String getSource() {
		return source;
	}

	public String getStatus() {
		return status;
	}

	public Instant getStartedAt() {
		return startedAt;
	}

	public Instant getFinishedAt() {
		return finishedAt;
	}

	public int getItemCount() {
		return itemCount;
	}

	public String getError() {
		return error;
	}
}
