package world.subculture.api.view;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import world.subculture.api.catalog.ProductRepository;

/** 조회수를 센다. 같은 사람이 같은 상품을 여러 번 열어도 하루에 한 번만 센다. */
@Service
public class ViewCounter {

	/** 하루에 기억할 (사람, 상품) 수. 넘으면 그날은 더 세지 않는다. */
	private static final int MAX_A_DAY = 50_000;

	private final ProductViewRepository views;

	private final ProductRepository products;

	/** 서버가 한 대뿐이라 메모리에만 둔다. 서버가 꺼졌다 켜지면 다시 셀 수 있다. */
	private final Set<String> seen = new HashSet<>();

	private LocalDate day;

	public ViewCounter(ProductViewRepository views, ProductRepository products) {
		this.views = views;
		this.products = products;
	}

	/** @param client 본 사람을 가르는 값. 저장하지 않는다 */
	@Transactional
	public void count(long productId, String client, Instant now) {
		if (!products.existsById(productId) || !firstToday(productId + ":" + client, now)) {
			return;
		}
		ProductView view = views.findById(productId).orElseGet(() -> new ProductView(productId));
		view.add(now);
		views.save(view);
	}

	private synchronized boolean firstToday(String key, Instant now) {
		LocalDate today = LocalDate.ofInstant(now, ZoneOffset.UTC);
		if (!today.equals(day)) {
			day = today;
			seen.clear();
		}
		return seen.size() < MAX_A_DAY && seen.add(key);
	}
}
