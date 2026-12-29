package world.subculture.api.feedback;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

/**
 * 한 사람이 제보를 쏟아붓지 못하게 막는다. 서버가 한 대뿐이라 메모리에만 세어 두고, 보낸 사람을 짐작할 값은 저장하지 않는다.
 */
@Component
public class SubmitLimiter {

	static final int PER_CLIENT = 5;

	static final int TOTAL = 200;

	private static final Duration CLIENT_WINDOW = Duration.ofMinutes(10);

	private static final Duration TOTAL_WINDOW = Duration.ofHours(24);

	private final Map<String, Deque<Instant>> byClient = new HashMap<>();

	private final Deque<Instant> all = new ArrayDeque<>();

	/** @param client 보낸 사람을 가르는 값. 웹이 주소를 알아볼 수 없게 바꿔서 준다 */
	public synchronized boolean allow(String client, Instant now) {
		byClient.values().removeIf(times -> {
			dropBefore(times, now.minus(CLIENT_WINDOW));
			return times.isEmpty();
		});
		dropBefore(all, now.minus(TOTAL_WINDOW));
		Deque<Instant> times = byClient.computeIfAbsent(client, k -> new ArrayDeque<>());
		if (times.size() >= PER_CLIENT || all.size() >= TOTAL) {
			return false;
		}
		times.add(now);
		all.add(now);
		return true;
	}

	private static void dropBefore(Deque<Instant> times, Instant oldest) {
		while (!times.isEmpty() && times.peekFirst().isBefore(oldest)) {
			times.removeFirst();
		}
	}
}
