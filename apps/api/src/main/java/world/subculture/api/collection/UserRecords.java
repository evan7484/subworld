package world.subculture.api.collection;

import java.time.Instant;

/** 한 사용자의 기록 수와 마지막으로 고친 때. */
public record UserRecords(Long userId, long count, Instant lastAt) {

	public UserRecords plus(UserRecords other) {
		return new UserRecords(userId, count + other.count, lastAt.isAfter(other.lastAt) ? lastAt : other.lastAt);
	}
}
