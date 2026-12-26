package world.subculture.api.figure;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 상품명으로 같은 피규어를 찾아 묶는다. 두 단계다.
 *
 * <ol>
 * <li>같은 작품에서 정리한 이름이 똑같은 상품을 묶는다. 한 쇼핑몰의 예약·입고·재판 상품이 여기서 모인다. 다만 이름이
 * 짧아 여러 피규어가 같은 이름을 쓸 수 있으므로 가격이 크게 다르면 나눈다.</li>
 * <li>쇼핑몰이 서로 다른 묶음끼리 이름이 충분히 비슷하고, 버전 표기가 같고, 가격이 비슷하면 합친다. 비슷한 정도는
 * 두 글자씩 끊은 조각이 겹치는 비율로 재는데, "POP UP PARADE"처럼 흔한 조각은 가볍게 친다.</li>
 * </ol>
 */
public final class FigureGrouper {

	/**
	 * @param price 원화 가격. 모르면 null
	 * @param workId 작품 ID. 모르면 null (이때는 이름이 똑같은 것끼리만 묶는다)
	 */
	public record Item(long id, String source, FigureTitle title, Long workId, Integer price) {

		/** 예약금 상품은 보통 정가의 20%를 받는다. */
		Integer fullPrice() {
			return price == null ? null : title.deposit() ? Integer.valueOf(price * 5) : price;
		}
	}

	/** 이름이 똑같을 때 같은 피규어로 보는 가격 차이 한도 (비싼 쪽 ÷ 싼 쪽). */
	private static final double SAME_NAME_PRICE_RATIO = 1.6;

	/** 이름이 비슷할 때 같은 피규어로 보는 가격 차이 한도. */
	private static final double SIMILAR_PRICE_RATIO = 1.5;

	/** 이름이 비슷하다고 보는 최소 겹침 비율. 실제 상품명으로 맞춰 본 값이다. */
	private static final double MIN_SIMILARITY = 0.55;

	private static final class Cluster {

		final List<Item> items = new ArrayList<>();

		final Set<String> sources = new HashSet<>();

		final Item first;

		final Set<String> pieces;

		int low;

		int high;

		Cluster(Item first) {
			this.first = first;
			this.pieces = pieces(first.title().text());
		}

		void add(Item item) {
			items.add(item);
			sources.add(item.source());
			Integer price = item.fullPrice();
			if (price != null) {
				low = low == 0 ? price : Math.min(low, price);
				high = Math.max(high, price);
			}
		}

		void absorb(Cluster other) {
			other.items.forEach(this::add);
		}
	}

	private record Pair(double score, Cluster a, Cluster b) {
	}

	private FigureGrouper() {
	}

	/** @return 같은 피규어로 본 상품끼리 묶은 목록. 모든 상품이 정확히 한 묶음에 들어간다 */
	public static List<List<Item>> group(Collection<Item> items) {
		List<Cluster> clusters = sameName(items);
		mergeSimilar(clusters, items.size());
		return clusters.stream().filter(c -> !c.items.isEmpty()).map(c -> List.copyOf(c.items)).toList();
	}

	private static List<Cluster> sameName(Collection<Item> items) {
		Map<String, List<Item>> byName = new LinkedHashMap<>();
		for (Item item : items) {
			// 이름이 통째로 꼬리표였던 상품은 다른 것과 묶지 않는다.
			String name = item.title().text().isEmpty() ? "#" + item.id() : item.workId() + "|" + item.title().text();
			byName.computeIfAbsent(name, k -> new ArrayList<>()).add(item);
		}
		List<Cluster> clusters = new ArrayList<>();
		for (List<Item> same : byName.values()) {
			same.sort(Comparator.comparing(Item::fullPrice, Comparator.nullsFirst(Comparator.naturalOrder()))
				.thenComparing(Item::id));
			Cluster current = null;
			for (Item item : same) {
				Integer price = item.fullPrice();
				if (current == null || (price != null && current.low > 0 && price > current.low * SAME_NAME_PRICE_RATIO)) {
					current = new Cluster(item);
					clusters.add(current);
				}
				current.add(item);
			}
		}
		return clusters;
	}

	private static void mergeSimilar(List<Cluster> clusters, int total) {
		Map<String, Integer> frequency = new HashMap<>();
		Map<Long, List<Cluster>> byWork = new HashMap<>();
		for (Cluster cluster : clusters) {
			cluster.pieces.forEach(piece -> frequency.merge(piece, 1, Integer::sum));
			if (cluster.first.workId() != null && !cluster.pieces.isEmpty()) {
				byWork.computeIfAbsent(cluster.first.workId(), k -> new ArrayList<>()).add(cluster);
			}
		}
		Map<String, Double> weight = new HashMap<>();
		frequency.forEach((piece, count) -> weight.put(piece, Math.log((double) Math.max(total, 2) / count) + 0.01));

		List<Pair> pairs = new ArrayList<>();
		for (List<Cluster> sameWork : byWork.values()) {
			for (int i = 0; i < sameWork.size(); i++) {
				for (int j = i + 1; j < sameWork.size(); j++) {
					Cluster a = sameWork.get(i);
					Cluster b = sameWork.get(j);
					if (!compatible(a, b)) {
						continue;
					}
					double score = similarity(a.pieces, b.pieces, weight);
					if (score >= MIN_SIMILARITY) {
						pairs.add(new Pair(score, a, b));
					}
				}
			}
		}
		// 가장 비슷한 짝부터 합친다. 합친 뒤에도 조건(쇼핑몰이 겹치지 않고 가격이 비슷함)이 맞는 짝만 이어서 합친다.
		pairs.sort(Comparator.comparingDouble(Pair::score)
			.reversed()
			.thenComparing(p -> p.a().first.id())
			.thenComparing(p -> p.b().first.id()));
		Map<Cluster, Cluster> mergedInto = new HashMap<>();
		for (Pair pair : pairs) {
			Cluster a = root(pair.a(), mergedInto);
			Cluster b = root(pair.b(), mergedInto);
			if (a == b || !compatible(a, b)) {
				continue;
			}
			a.absorb(b);
			b.items.clear();
			mergedInto.put(b, a);
		}
	}

	private static Cluster root(Cluster cluster, Map<Cluster, Cluster> mergedInto) {
		Cluster current = cluster;
		while (mergedInto.containsKey(current)) {
			current = mergedInto.get(current);
		}
		return current;
	}

	/** 한 쇼핑몰이 비슷한 이름으로 따로 올린 상품은 대개 다른 버전이라, 쇼핑몰이 겹치면 합치지 않는다. */
	private static boolean compatible(Cluster a, Cluster b) {
		if (!a.first.title().marks().equals(b.first.title().marks())) {
			return false;
		}
		for (String source : a.sources) {
			if (b.sources.contains(source)) {
				return false;
			}
		}
		if (a.low == 0 || b.low == 0) {
			return true;
		}
		return Math.max(a.high, b.high) <= Math.min(a.low, b.low) * SIMILAR_PRICE_RATIO;
	}

	private static Set<String> pieces(String text) {
		Set<String> pieces = new HashSet<>();
		for (int i = 0; i + 2 <= text.length(); i++) {
			pieces.add(text.substring(i, i + 2));
		}
		return pieces;
	}

	private static double similarity(Set<String> a, Set<String> b, Map<String, Double> weight) {
		double shared = 0;
		double all = 0;
		for (String piece : a) {
			double w = weight.get(piece);
			all += w;
			if (b.contains(piece)) {
				shared += w;
			}
		}
		for (String piece : b) {
			if (!a.contains(piece)) {
				all += weight.get(piece);
			}
		}
		return all == 0 ? 0 : shared / all;
	}

}
