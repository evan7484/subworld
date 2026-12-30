package world.subculture.api.web;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import world.subculture.api.collection.AppUser;
import world.subculture.api.collection.AppUserRepository;
import world.subculture.api.collection.FigureRecordRepository;
import world.subculture.api.collection.NendoroidRecordRepository;
import world.subculture.api.collection.UserRecords;
import world.subculture.api.push.PushSubscriptionRepository;

/** 관리자가 보는 사용자 현황. 웹이 관리자인지 확인한 뒤에 부른다. 무엇을 샀는지 같은 기록의 내용은 주지 않는다. */
@RestController
public class UserAdminController {

	private static final int PAGE_SIZE = 30;

	private final AppUserRepository users;

	private final NendoroidRecordRepository nendoroids;

	private final FigureRecordRepository figures;

	private final PushSubscriptionRepository pushes;

	private final InternalGuard guard;

	public UserAdminController(AppUserRepository users, NendoroidRecordRepository nendoroids,
			FigureRecordRepository figures, PushSubscriptionRepository pushes, InternalGuard guard) {
		this.users = users;
		this.nendoroids = nendoroids;
		this.figures = figures;
		this.pushes = pushes;
		this.guard = guard;
	}

	/** @param lastRecordAt 마지막으로 기록을 고친 때. 기록이 없으면 null */
	public record UserItem(Long id, String nickname, String provider, Instant createdAt, long records,
			Instant lastRecordAt) {
	}

	/**
	 * @param joinedThisWeek 최근 7일에 가입한 사람
	 * @param activeThisMonth 최근 30일에 기록을 고친 사람
	 * @param pushBrowsers 알림을 켠 브라우저. 계정과 잇지 않아 사람 수와 다르다
	 */
	public record UserStats(long total, long joinedThisWeek, long activeThisMonth, long kakao, long google,
			long pushBrowsers, PageResponse<UserItem> users) {
	}

	@GetMapping("/api/internal/admin/users")
	@Transactional(readOnly = true)
	public UserStats users(@RequestHeader(name = "X-Internal-Token", required = false) String token,
			@RequestParam(defaultValue = "1") int page) {
		guard.authorize(token);
		Instant now = Instant.now();
		Instant monthAgo = now.minus(Duration.ofDays(30));
		Set<Long> active = new HashSet<>(nendoroids.findActiveUserIds(monthAgo));
		active.addAll(figures.findActiveUserIds(monthAgo));

		Page<AppUser> found = users
			.findAll(PageRequest.of(Math.max(page, 1) - 1, PAGE_SIZE, Sort.by(Sort.Order.desc("id"))));
		List<Long> ids = found.stream().map(AppUser::getId).toList();
		Map<Long, UserRecords> records = new HashMap<>();
		if (!ids.isEmpty()) {
			Stream.concat(nendoroids.countByUsers(ids).stream(), figures.countByUsers(ids).stream())
				.forEach(r -> records.merge(r.userId(), r, UserRecords::plus));
		}
		return new UserStats(users.count(), users.countByCreatedAtAfter(now.minus(Duration.ofDays(7))), active.size(),
				users.countByProvider("kakao"), users.countByProvider("google"), pushes.count(),
				PageResponse.of(found, u -> {
					UserRecords r = records.get(u.getId());
					return new UserItem(u.getId(), u.getNickname(), u.getProvider(), u.getCreatedAt(),
							r == null ? 0 : r.count(), r == null ? null : r.lastAt());
				}));
	}
}
