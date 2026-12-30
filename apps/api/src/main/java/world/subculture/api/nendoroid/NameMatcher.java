package world.subculture.api.nendoroid;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 쇼핑몰의 상품명을 보고 어느 넨도로이드인지 고른다. 쇼핑몰마다 띄어쓰기와 표기가 조금씩 달라, 두 글자씩 잘라 얼마나 겹치는지로 견준다.
 */
@Component
public class NameMatcher {

	/** 이름의 이만큼은 상품명에 있어야 후보로 본다. */
	private static final double MIN_COVER = 0.6;

	private static final int MAX_FOUND = 6;

	private final NendoroidRepository nendoroids;

	public NameMatcher(NendoroidRepository nendoroids) {
		this.nendoroids = nendoroids;
	}

	private record Scored(Nendoroid nendoroid, double score) {
	}

	/** @return 가까운 순서. 상품명에 번호가 있으면 그 하나만 */
	@Transactional(readOnly = true)
	public List<Nendoroid> find(String title) {
		Optional<Nendoroid> byNumber = ShopTitle.parse(title).flatMap(t -> nendoroids.findByNumber(t.number()));
		if (byNumber.isPresent()) {
			return List.of(byNumber.get());
		}
		Set<String> given = pairs(title);
		// 두 글자 이하인 이름은 다른 말의 일부와 겹치기 쉬워, 따로 떨어진 단어일 때만 맞는 것으로 본다.
		Set<String> words = Arrays.stream(clean(title).split("[^\\p{L}\\p{N}]+")).filter(w -> !w.isEmpty()).collect(Collectors.toSet());
		return nendoroids.findAllWithWork()
			.stream()
			.map(n -> new Scored(n, Math.max(score(given, words, n.getNameKo(), n.getSeriesKo()),
					score(given, words, n.getNameJa(), n.getSeriesJa()))))
			.filter(s -> s.score() > 0)
			.sorted(Comparator.comparingDouble(Scored::score)
				.reversed()
				.thenComparing(s -> s.nendoroid().getNumberValue(), Comparator.reverseOrder()))
			.limit(MAX_FOUND)
			.map(Scored::nendoroid)
			.toList();
	}

	/** 겹친 만큼 더하고 이름에서 빠진 만큼 뺀다. 그래야 "렌"보다 "렌 NT"가, 의상 이름이 없는 상품명에는 기본판이 앞선다. */
	private static double score(Set<String> given, Set<String> words, String name, String series) {
		if (name == null) {
			return 0;
		}
		Set<String> wanted = pairs(name);
		if (wanted.isEmpty()) {
			return 0;
		}
		long hit = wanted.size() == 1 ? (words.contains(letters(name)) ? 1 : 0)
				: wanted.stream().filter(given::contains).count();
		if (hit < wanted.size() * MIN_COVER) {
			return 0;
		}
		Set<String> work = series == null ? Set.of() : pairs(series);
		double sameWork = work.isEmpty() ? 0 : (double) work.stream().filter(given::contains).count() / work.size();
		return hit - (wanted.size() - hit) + sameWork;
	}

	private static String clean(String text) {
		return Normalizer.normalize(text, Normalizer.Form.NFKC)
			.toLowerCase(Locale.ROOT)
			.replaceAll("넨도로이드|ねんどろいど|nendoroid|버전|ver", " ");
	}

	private static String letters(String text) {
		return clean(text).replaceAll("[^\\p{L}\\p{N}]", "");
	}

	private static Set<String> pairs(String text) {
		String plain = letters(text);
		Set<String> pairs = new HashSet<>();
		for (int i = 0; i + 2 <= plain.length(); i++) {
			pairs.add(plain.substring(i, i + 2));
		}
		if (plain.length() == 1) {
			pairs.add(plain);
		}
		return pairs;
	}
}
