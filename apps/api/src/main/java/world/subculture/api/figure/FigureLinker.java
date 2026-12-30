package world.subculture.api.figure;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import world.subculture.api.Jobs;
import world.subculture.api.catalog.Product;
import world.subculture.api.catalog.ProductRepository;
import world.subculture.api.catalog.Work;

/**
 * 쇼핑몰의 피규어 상품을 {@link Figure}로 묶는다. 번호 있는 넨도로이드는 넨도 도감이 번호로 따로 묶으므로 여기서
 * 빼고, 번호가 없는 넨도로이드 돌은 종류를 달리해 여기서 묶는다.
 *
 * 다시 묶어도 피규어 ID가 바뀌지 않게, 묶음마다 그 상품들이 전에 가장 많이 속해 있던 피규어를 이어 쓴다. 사용자의
 * 기록이 피규어 ID를 가리키기 때문이다. 관리자가 직접 옮긴 상품({@code figureLocked})은 건드리지 않는다.
 */
@Service
public class FigureLinker {

	private static final Logger log = LoggerFactory.getLogger(FigureLinker.class);

	public record Result(int products, int figures, int grouped) {
	}

	private final ProductRepository products;

	private final FigureRepository figures;

	public FigureLinker(ProductRepository products, FigureRepository figures) {
		this.products = products;
		this.figures = figures;
	}

	/** 피규어 묶음이 생기기 전에 수집된 상품을 다음 크롤링을 기다리지 않고 묶는다. */
	@EventListener(classes = ApplicationReadyEvent.class, condition = Jobs.ENABLED)
	@Transactional
	public void backfill() {
		if (figures.count() == 0 || figures.existsByKindIsNull()) {
			relink();
		}
	}

	@Transactional
	public Result relink() {
		Instant now = Instant.now();
		List<Product> all = products.findFigureProducts();
		Set<Long> eligible = new HashSet<>();
		Map<Long, Product> byId = new HashMap<>();
		List<FigureGrouper.Item> items = new ArrayList<>();
		List<FigureGrouper.Item> dolls = new ArrayList<>();
		Set<Long> claimed = new HashSet<>();
		for (Product product : all) {
			eligible.add(product.getId());
			if (product.isFigureLocked() && product.getFigure() != null) {
				continue;
			}
			byId.put(product.getId(), product);
			Work work = product.getWork();
			(FigureTitle.isNendoroidDoll(product.getTitle()) ? dolls : items).add(new FigureGrouper.Item(product.getId(), product.getSource(),
					FigureTitle.parse(product.getTitle(), work != null ? work.getTitle() : null),
					work != null ? work.getId() : null, product.getPrice()));
		}
		// 피규어가 아니게 된 상품(종류가 바뀌었거나 넨도로이드로 확인됨)은 묶음에서 뺀다.
		for (Product product : products.findByFigureIsNotNull()) {
			if (!eligible.contains(product.getId())) {
				product.setFigure(null, false);
			}
		}

		// 넨도로이드 돌은 피규어와 따로 묶는다. 같은 캐릭터의 스케일 피규어와 섞이면 안 된다.
		List<List<FigureGrouper.Item>> groups = new ArrayList<>(FigureGrouper.group(items));
		groups.addAll(FigureGrouper.group(dolls));
		// 큰 묶음이 먼저 예전 피규어를 이어받는다.
		groups.sort(Comparator.comparingInt((List<FigureGrouper.Item> g) -> -g.size()).thenComparing(g -> g.getFirst().id()));
		int grouped = 0;
		for (List<FigureGrouper.Item> group : groups) {
			Map<Figure, Integer> votes = new HashMap<>();
			for (FigureGrouper.Item item : group) {
				Figure previous = byId.get(item.id()).getFigure();
				if (previous != null && !claimed.contains(previous.getId())) {
					votes.merge(previous, 1, Integer::sum);
				}
			}
			Figure figure = votes.entrySet()
				.stream()
				.max(Map.Entry.<Figure, Integer>comparingByValue()
					.thenComparing(e -> -e.getKey().getId()))
				.map(Map.Entry::getKey)
				.orElseGet(() -> figures.save(new Figure(now)));
			claimed.add(figure.getId());
			for (FigureGrouper.Item item : group) {
				byId.get(item.id()).setFigure(figure, false);
			}
			grouped += group.size() > 1 ? 1 : 0;
		}
		products.flush();
		refreshAll();
		Result result = new Result(all.size(), claimed.size(), grouped);
		log.info("피규어 묶기: 상품 {}개 → 피규어 {}종 (둘 이상 묶인 것 {}종)", result.products(), result.figures(),
				result.grouped());
		return result;
	}

	/**
	 * 관리자가 상품을 다른 피규어로 옮기거나 떼어낸다. 옮긴 상품은 다시 묶을 때 건드리지 않는다.
	 *
	 * @param target 옮길 피규어. null이면 이 상품만의 새 피규어를 만든다
	 */
	@Transactional
	public Figure move(Product product, Figure target) {
		Figure previous = product.getFigure();
		Figure figure = target != null ? target : figures.save(new Figure(Instant.now()));
		product.setFigure(figure, true);
		products.flush();
		refresh(figure);
		if (previous != null && !previous.getId().equals(figure.getId())) {
			refresh(previous);
		}
		return figure;
	}

	private void refreshAll() {
		Map<Long, List<Product>> byFigure = new HashMap<>();
		for (Product product : products.findByFigureIsNotNull()) {
			byFigure.computeIfAbsent(product.getFigure().getId(), k -> new ArrayList<>()).add(product);
		}
		for (Figure figure : figures.findAll()) {
			summarize(figure, byFigure.getOrDefault(figure.getId(), List.of()));
		}
	}

	private void refresh(Figure figure) {
		summarize(figure, products.findByFigureIdOrderByPriceAsc(figure.getId()));
	}

	private static void summarize(Figure figure, List<Product> offers) {
		if (offers.isEmpty()) {
			figure.markUnavailable();
			return;
		}
		record Named(Product product, FigureTitle title) {
		}
		List<Named> named = offers.stream().map(p -> new Named(p, FigureTitle.parse(p.getTitle(), null))).toList();
		// 대표 이름: 사진이 있는 상품 중 띄어쓰기가 된 표기("귀멸의칼날토미오카기유"보다 "토미오카 기유"),
		// 그중 짧은 것. 짧은 쪽이 쇼핑몰 꼬리표가 적다.
		Named best = named.stream()
			.min(Comparator.comparing((Named n) -> n.product().getImageUrl() == null)
				.thenComparing(n -> averageWordLength(n.title().display()))
				.thenComparing(n -> n.title().display().length())
				.thenComparing(n -> n.product().getId()))
			.orElseThrow();
		Work work = offers.stream().map(Product::getWork).filter(Objects::nonNull).findFirst().orElse(null);
		Set<String> titles = new TreeSet<>();
		offers.forEach(p -> titles.add(p.getTitle().toLowerCase()));
		String searchText = String.join(" / ", titles) + (work != null ? " / " + work.getTitle().toLowerCase() : "");
		boolean doll = offers.stream().anyMatch(p -> FigureTitle.isNendoroidDoll(p.getTitle()));
		figure.describe(doll ? Figure.Kind.NENDOROID_DOLL : Figure.Kind.FIGURE, best.title().display(), best.product().getImageUrl(), work,
				searchText.length() > 2000 ? searchText.substring(0, 2000) : searchText);

		boolean soldOut = offers.stream().allMatch(Product::isSoldOut);
		Integer minPrice = named.stream()
			.filter(n -> soldOut || !n.product().isSoldOut())
			.filter(n -> !n.title().deposit())
			.map(n -> n.product().getPrice())
			.filter(Objects::nonNull)
			.min(Comparator.naturalOrder())
			.orElseGet(() -> offers.stream()
				.filter(p -> soldOut || !p.isSoldOut())
				.map(Product::getPrice)
				.filter(Objects::nonNull)
				.min(Comparator.naturalOrder())
				.orElse(null));
		figure.summarize(minPrice, soldOut, offers.size(), (int) offers.stream().map(Product::getSource).distinct().count(),
				offers.stream().map(Product::getFirstSeenAt).max(Comparator.naturalOrder()).orElseThrow());
	}

	private static long averageWordLength(String text) {
		String[] words = text.split("\\s+");
		return Math.round((double) text.replaceAll("\\s", "").length() / words.length);
	}

}
