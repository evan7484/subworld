package world.subculture.api.web;

import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import world.subculture.api.catalog.ProductRepository;
import world.subculture.api.nendoroid.Nendoroid;
import world.subculture.api.nendoroid.NendoroidRepository;
import world.subculture.api.web.NendoroidController.NendoroidItem;

/** 도감 항목의 발매 예정 월. 예약 기록에 발매월을 채울 때 쓴다. */
@RestController
public class ReleaseMonthController {

	private static final int MAX_ITEMS = 200;

	private static final Pattern ITEM_KEY = Pattern.compile("n:[0-9a-z-]{1,10}|f:[1-9]\\d{0,17}");

	private final ProductRepository products;

	private final NendoroidRepository nendoroids;

	public ReleaseMonthController(ProductRepository products, NendoroidRepository nendoroids) {
		this.products = products;
		this.nendoroids = nendoroids;
	}

	/** @param price 국내에서 파는 곳의 최저가. 파는 곳이 없으면 null */
	public record NendoroidRelease(String month, Integer price, NendoroidItem nendoroid) {
	}

	/** 앞으로 나올(재판 포함) 넨도로이드 전부. 발매 월, 번호순. */
	@GetMapping("/api/releases/nendoroids")
	@Transactional(readOnly = true)
	public List<NendoroidRelease> nendoroidReleases() {
		String month = YearMonth.now(ZoneId.of("Asia/Seoul")).toString();
		Map<String, String> months = new HashMap<>();
		Map<String, Integer> prices = new HashMap<>();
		List<String> numbers = new ArrayList<>(products.findUpcomingNendoroidNumbers(month));
		nendoroids.findByUpcomingMonthGreaterThanEqual(month).forEach(n -> {
			months.put(n.getNumber(), n.getUpcomingMonth());
			if (!numbers.contains(n.getNumber())) {
				numbers.add(n.getNumber());
			}
		});
		if (numbers.isEmpty()) {
			return List.of();
		}
		products.summarizeNendoroids(numbers, month).forEach(o -> {
			prices.put(o.getItem(), o.getPrice());
			if (o.getReleaseMonth() != null) {
				months.putIfAbsent(o.getItem(), o.getReleaseMonth());
			}
		});
		return nendoroids.findByNumberIn(numbers)
			.stream()
			.filter(n -> months.containsKey(n.getNumber()))
			.sorted(Comparator.comparing((Nendoroid n) -> months.get(n.getNumber()))
				.thenComparing(Nendoroid::getNumberValue, Comparator.reverseOrder())
				.thenComparing(Nendoroid::getNumber))
			.map(n -> new NendoroidRelease(months.get(n.getNumber()), prices.get(n.getNumber()), NendoroidItem.of(n)))
			.toList();
	}

	/**
	 * 이번 달 이후의 발매 월. 넨도로이드는 공식 정보를 먼저 쓰고, 없으면 쇼핑몰 상품명에 적힌 가장 이른 달이다. 모르는 항목은 빠진다.
	 * @param items "n:3003,f:26270"
	 */
	@GetMapping("/api/release-months")
	@Transactional(readOnly = true)
	public Map<String, String> months(@RequestParam String items) {
		List<String> keys = Arrays.stream(items.split(","))
			.filter(k -> ITEM_KEY.matcher(k).matches())
			.distinct()
			.limit(MAX_ITEMS)
			.toList();
		List<String> numbers = keys.stream().filter(k -> k.startsWith("n:")).map(k -> k.substring(2)).toList();
		List<Long> figures = keys.stream().filter(k -> k.startsWith("f:")).map(k -> Long.valueOf(k.substring(2))).toList();
		String month = YearMonth.now(ZoneId.of("Asia/Seoul")).toString();
		Map<String, String> found = new HashMap<>();
		if (!numbers.isEmpty()) {
			products.summarizeNendoroids(numbers, month).forEach(o -> found.put("n:" + o.getItem(), o.getReleaseMonth()));
			// 발매가 밀리면 공식 정보가 먼저 바뀌므로 쇼핑몰보다 앞세운다.
			nendoroids.findByNumberIn(numbers)
				.stream()
				.filter(n -> n.getUpcomingMonth() != null && n.getUpcomingMonth().compareTo(month) >= 0)
				.forEach(n -> found.put("n:" + n.getNumber(), n.getUpcomingMonth()));
		}
		if (!figures.isEmpty()) {
			products.summarizeFigures(figures, month).forEach(o -> found.put("f:" + o.getItem(), o.getReleaseMonth()));
		}
		found.values().removeIf(java.util.Objects::isNull);
		return found;
	}
}
