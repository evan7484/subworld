package world.subculture.api.push;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import world.subculture.api.catalog.ProductRepository;
import world.subculture.api.catalog.ProductRepository.OfferSummary;
import world.subculture.api.figure.FigureRepository;
import world.subculture.api.nendoroid.Nendoroid;
import world.subculture.api.nendoroid.NendoroidRepository;

/**
 * 찜하거나 예약한 도감 항목의 소식을 찾는다. 보내는 일은 웹이 한다.
 *
 * <p>
 * 소식을 꺼내 가면 그 상태를 기억해 같은 소식을 두 번 주지 않는다. 그래서 보내다 실패한 소식은 사라질 수 있다. 같은 알림이 거듭 울리는
 * 것보다 낫다.
 */
@Service
public class PushService {

	/** 한 브라우저가 기다릴 수 있는 항목 수. */
	static final int MAX_ITEMS = 500;

	/** 가짜 구독으로 DB를 채우지 못하게 막는다. 무료 DB는 1GB다. */
	static final long MAX_SUBSCRIPTIONS = 3_000;

	/** 이보다 적게 내린 것은 알리지 않는다. */
	private static final double MIN_DROP = 0.03;

	/** 품절이 풀렸다 말았다 하는 상품이 날마다 울리지 않게, 한 번 알리면 이만큼 쉰다. */
	private static final Duration RESTOCK_REST = Duration.ofDays(14);

	private static final int BATCH = 100;

	private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

	private static final Pattern ITEM_KEY = Pattern.compile("n:[0-9a-z-]{1,10}|f:[1-9]\\d{0,17}");

	private static final Pattern BASE64URL = Pattern.compile("[A-Za-z0-9_-]{16,120}={0,2}");

	/** 브라우저 회사들의 푸시 서버. 아무 주소나 받으면 우리 서버가 남의 서버에 요청을 보내는 데 쓰일 수 있다. */
	private static final Pattern PUSH_HOST = Pattern.compile(
			"fcm\\.googleapis\\.com|([a-z0-9-]+\\.)*push\\.services\\.mozilla\\.com|([a-z0-9-]+\\.)*push\\.apple\\.com|([a-z0-9-]+\\.)*notify\\.windows\\.com");

	private final PushSubscriptionRepository subscriptions;

	private final PushWatchRepository watches;

	private final ProductRepository products;

	private final NendoroidRepository nendoroids;

	private final FigureRepository figures;

	public PushService(PushSubscriptionRepository subscriptions, PushWatchRepository watches,
			ProductRepository products, NendoroidRepository nendoroids, FigureRepository figures) {
		this.subscriptions = subscriptions;
		this.watches = watches;
		this.products = products;
		this.nendoroids = nendoroids;
		this.figures = figures;
	}

	public record Item(String key, boolean wish) {
	}

	public enum Kind {

		PRICE, ON_SALE, RESTOCK, RELEASE

	}

	/** @param oldPrice 가격이 내렸을 때 견준 가격. 다른 소식이면 null */
	public record News(Kind kind, String key, String name, Integer price, Integer oldPrice) {
	}

	public record Delivery(Long id, String endpoint, String p256dh, String auth, List<News> news) {
	}

	/** @param next 이어서 부를 때 넘길 값. 더 없으면 null */
	public record Batch(List<Delivery> deliveries, Long next) {
	}

	public static boolean isPushEndpoint(String endpoint) {
		if (endpoint == null || endpoint.length() > 1000) {
			return false;
		}
		try {
			URI uri = URI.create(endpoint);
			return "https".equals(uri.getScheme()) && uri.getPort() == -1 && uri.getUserInfo() == null
					&& uri.getHost() != null && PUSH_HOST.matcher(uri.getHost()).matches();
		}
		catch (IllegalArgumentException e) {
			return false;
		}
	}

	@Transactional(readOnly = true)
	public boolean knows(String endpoint) {
		return subscriptions.findByEndpoint(endpoint).isPresent();
	}

	/** 알림을 켜거나, 찜이 바뀌었을 때 기다릴 항목을 통째로 맞춘다. 새 항목은 지금 가격부터 견준다. */
	@Transactional
	public void subscribe(String endpoint, String p256dh, String auth, List<Item> items) {
		if (!isPushEndpoint(endpoint) || p256dh == null || auth == null || !BASE64URL.matcher(p256dh).matches()
				|| !BASE64URL.matcher(auth).matches() || auth.length() > 60) {
			throw new IllegalArgumentException("구독 정보가 올바르지 않음");
		}
		PushSubscription subscription = subscriptions.findByEndpoint(endpoint).orElse(null);
		if (subscription == null) {
			if (subscriptions.count() >= MAX_SUBSCRIPTIONS) {
				throw new IllegalArgumentException("구독이 너무 많음");
			}
			subscription = new PushSubscription(endpoint, Instant.now());
		}
		subscription.setKeys(p256dh, auth);
		subscription = subscriptions.save(subscription);

		Map<String, Boolean> wanted = new HashMap<>();
		for (Item item : items) {
			if (item.key() != null && ITEM_KEY.matcher(item.key()).matches() && wanted.size() < MAX_ITEMS) {
				wanted.put(item.key(), item.wish());
			}
		}
		wanted.keySet().retainAll(inCatalog(wanted.keySet()));
		Map<String, PushWatch> existing = watches.findBySubscriptionIdIn(List.of(subscription.getId()))
			.stream()
			.collect(Collectors.toMap(PushWatch::getItemKey, w -> w));
		watches.deleteAll(existing.values().stream().filter(w -> !wanted.containsKey(w.getItemKey())).toList());
		List<String> added = wanted.keySet().stream().filter(key -> !existing.containsKey(key)).toList();
		Map<String, OfferSummary> offers = offers(added, thisMonth());
		for (String key : added) {
			OfferSummary offer = offers.get(key);
			watches.save(new PushWatch(subscription.getId(), key, wanted.get(key), offer != null ? offer.getPrice() : null,
					offer != null ? offer.getOpen() == 0 : null));
		}
		existing.forEach((key, watch) -> {
			if (wanted.containsKey(key)) {
				watch.setWish(wanted.get(key));
			}
		});
	}

	@Transactional
	public void unsubscribe(String endpoint) {
		subscriptions.findByEndpoint(endpoint).ifPresent(s -> remove(List.of(s.getId())));
	}

	/** 브라우저에서 알림을 껐거나 사라진 구독을 지운다. */
	@Transactional
	public void remove(Collection<Long> ids) {
		if (!ids.isEmpty()) {
			watches.deleteOf(ids);
			subscriptions.deleteAllByIdInBatch(ids);
		}
	}

	/** 다음 묶음의 구독에서 새 소식이 있는 것만 꺼낸다. */
	@Transactional
	public Batch claim(long after) {
		List<PushSubscription> page = subscriptions.findByIdGreaterThanOrderById(after, Limit.of(BATCH));
		if (page.isEmpty()) {
			return new Batch(List.of(), null);
		}
		List<PushWatch> all = watches.findBySubscriptionIdIn(page.stream().map(PushSubscription::getId).toList());
		String month = thisMonth();
		Map<String, OfferSummary> offers = offers(all.stream().map(PushWatch::getItemKey).distinct().toList(), month);
		Map<Long, List<News>> news = new HashMap<>();
		for (PushWatch watch : all) {
			News found = check(watch, offers.get(watch.getItemKey()), month);
			if (found != null) {
				news.computeIfAbsent(watch.getSubscriptionId(), k -> new ArrayList<>()).add(found);
			}
		}
		Map<String, String> names = names(news.values().stream().flatMap(List::stream).map(News::key).distinct().toList());
		List<Delivery> deliveries = page.stream()
			.filter(s -> news.containsKey(s.getId()))
			.map(s -> new Delivery(s.getId(), s.getEndpoint(), s.getP256dh(), s.getAuth(),
					news.get(s.getId())
						.stream()
						.filter(n -> names.containsKey(n.key()))
						.map(n -> new News(n.kind(), n.key(), names.get(n.key()), n.price(), n.oldPrice()))
						.toList()))
			.filter(d -> !d.news().isEmpty())
			.toList();
		return new Batch(deliveries, page.size() == BATCH ? page.getLast().getId() : null);
	}

	/** 한 항목에서 가장 알릴 만한 소식 하나를 고르고, 지금 상태를 기억한다. */
	private static News check(PushWatch watch, OfferSummary offer, String month) {
		Integer before = watch.getLastPrice();
		Integer now = offer != null ? offer.getPrice() : null;
		// 가장 싼 곳이 품절돼 오른 값은 기억하지 않는다. 기억하면 그곳이 다시 팔 때마다 값이 내렸다고 알리게 된다.
		boolean cheapestSoldOut = now != null && before != null && now > before && offer.getLowest() <= before;
		watch.setLastPrice(now != null && !cheapestSoldOut ? now : before);
		boolean restocked = offer != null && offer.getOpen() > 0 && Boolean.TRUE.equals(watch.getSoldOut());
		if (offer != null) {
			watch.setSoldOut(offer.getOpen() == 0);
		}
		boolean releasing = offer != null && month.equals(offer.getReleaseMonth()) && !month.equals(watch.getReleaseTold());
		if (releasing) {
			watch.setReleaseTold(month);
		}
		if (watch.isWish() && restocked) {
			Instant told = watch.getRestockToldAt();
			if (told == null || told.isBefore(Instant.now().minus(RESTOCK_REST))) {
				watch.setRestockToldAt(Instant.now());
				return new News(Kind.RESTOCK, watch.getItemKey(), null, now, null);
			}
		}
		if (watch.isWish() && now != null && before == null) {
			return new News(Kind.ON_SALE, watch.getItemKey(), null, now, null);
		}
		if (watch.isWish() && now != null && now <= before * (1 - MIN_DROP)) {
			return new News(Kind.PRICE, watch.getItemKey(), null, now, before);
		}
		return releasing ? new News(Kind.RELEASE, watch.getItemKey(), null, now, null) : null;
	}

	private static String thisMonth() {
		return YearMonth.now(SEOUL).toString();
	}

	private Map<String, OfferSummary> offers(Collection<String> keys, String month) {
		Map<String, OfferSummary> found = new HashMap<>();
		List<String> numbers = ids(keys, "n:", Function.identity());
		List<Long> figureIds = ids(keys, "f:", Long::valueOf);
		if (!numbers.isEmpty()) {
			products.summarizeNendoroids(numbers, month).forEach(o -> found.put("n:" + o.getItem(), o));
		}
		if (!figureIds.isEmpty()) {
			products.summarizeFigures(figureIds, month).forEach(o -> found.put("f:" + o.getItem(), o));
		}
		return found;
	}

	/** 도감에 있는 항목만 남긴다. */
	private Set<String> inCatalog(Collection<String> keys) {
		Set<String> found = new HashSet<>();
		List<String> numbers = ids(keys, "n:", Function.identity());
		List<Long> figureIds = ids(keys, "f:", Long::valueOf);
		if (!numbers.isEmpty()) {
			nendoroids.findByNumberIn(numbers).forEach(n -> found.add("n:" + n.getNumber()));
		}
		if (!figureIds.isEmpty()) {
			figures.findByIdIn(figureIds).forEach(f -> found.add("f:" + f.getId()));
		}
		return found;
	}

	private Map<String, String> names(Collection<String> keys) {
		Map<String, String> found = new HashMap<>();
		List<String> numbers = ids(keys, "n:", Function.identity());
		List<Long> figureIds = ids(keys, "f:", Long::valueOf);
		if (!numbers.isEmpty()) {
			for (Nendoroid n : nendoroids.findByNumberIn(numbers)) {
				found.put("n:" + n.getNumber(), "넨도로이드 " + (n.getNameKo() != null ? n.getNameKo() : n.getNameJa()));
			}
		}
		if (!figureIds.isEmpty()) {
			figures.findByIdIn(figureIds).forEach(f -> found.put("f:" + f.getId(), f.getName()));
		}
		return found;
	}

	private static <T> List<T> ids(Collection<String> keys, String prefix, Function<String, T> parse) {
		return keys.stream().filter(k -> k.startsWith(prefix)).map(k -> parse.apply(k.substring(2))).toList();
	}
}
