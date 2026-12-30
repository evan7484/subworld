package world.subculture.api.search;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import world.subculture.api.catalog.FigureClass;
import world.subculture.api.catalog.ProductFilter;
import world.subculture.api.catalog.ProductRepository;
import world.subculture.api.catalog.ProductType;
import world.subculture.api.catalog.TextKeys;
import world.subculture.api.catalog.Work;
import world.subculture.api.catalog.WorkRepository;
import world.subculture.api.nendoroid.NendoroidRepository;

/** 검색 화면에 곁들이는 것: 오타를 고친 검색어, 관련 작품, 관련 검색어. */
@Service
public class SearchService {

	private static final int MAX_WORKS = 6;

	private static final int MAX_CHARACTERS = 6;

	/** 관련 작품을 짐작할 때 살펴보는 상품 수. */
	private static final int SAMPLE = 60;

	/** 관련 검색어를 만들 만큼 상품이 있는 종류만 보여준다. */
	private static final int MIN_PRODUCTS = 3;

	private final SearchParser parser;

	private final SpellingFixer fixer;

	private final SearchDictionary dictionary;

	private final ProductRepository products;

	private final WorkRepository works;

	private final NendoroidRepository nendoroids;

	public SearchService(SearchParser parser, SpellingFixer fixer, SearchDictionary dictionary,
			ProductRepository products, WorkRepository works,
			NendoroidRepository nendoroids) {
		this.parser = parser;
		this.fixer = fixer;
		this.dictionary = dictionary;
		this.products = products;
		this.works = works;
		this.nendoroids = nendoroids;
	}

	/**
	 * @param corrected 결과가 없어 고친 검색어. 고칠 필요가 없거나 고쳐도 결과가 없으면 null
	 * @param terms 이어서 찾아볼 만한 검색어
	 */
	public record Related(String corrected, List<Work> works, List<String> terms) {
	}

	@Transactional(readOnly = true)
	public Related related(String q) {
		SearchQuery query = parser.parse(q);
		if (query == null) {
			return new Related(null, List.of(), List.of());
		}
		String corrected = null;
		if (!products.exists(only(query))) {
			String fixed = fixer.fix(q);
			SearchQuery fixedQuery = parser.parse(fixed);
			if (fixedQuery == null || !products.exists(only(fixedQuery))) {
				return new Related(null, List.of(), List.of());
			}
			corrected = fixed;
			query = fixedQuery;
		}
		List<Work> found = relatedWorks(query);
		return new Related(corrected, found, found.isEmpty() ? List.of() : terms(query, found.getFirst()));
	}

	/**
	 * 입력하는 동안 추천할 이름.
	 *
	 * @param workId 작품이면 그 작품, 캐릭터면 나온 작품
	 * @param work 캐릭터가 나온 작품명. 작품이면 null
	 * @param nicknames 줄임말의 키 ("블아")
	 */
	public record Name(String label, Long workId, String work, int products, List<String> nicknames) {
	}

	/** 상품이 있는 작품과 거기 나오는 캐릭터 전부. 상품이 많은 작품이 앞에 온다. */
	@Transactional(readOnly = true)
	public List<Name> names() {
		Map<Long, List<String>> nicknames = new HashMap<>();
		parser.index()
			.nicknames()
			.forEach((nickname, ids) -> ids
				.forEach(id -> nicknames.computeIfAbsent(id, k -> new ArrayList<>()).add(nickname)));
		Map<Long, List<String>> characters = new HashMap<>();
		nendoroids.findCharacterRows()
			.forEach(row -> characters.computeIfAbsent(row.getWorkId(), k -> new ArrayList<>()).add(row.getName()));
		List<Name> names = new ArrayList<>();
		works.findAll()
			.stream()
			.filter(w -> w.getProductCount() > 0)
			.sorted(Comparator.comparingInt(Work::getProductCount).reversed())
			.forEach(w -> {
				names.add(new Name(w.getTitle(), w.getId(), null, w.getProductCount(),
						nicknames.getOrDefault(w.getId(), List.of())));
				CharacterNames.popular(characters.getOrDefault(w.getId(), List.of()), w.getTitle())
					.forEach(name -> names.add(new Name(name, w.getId(), w.getTitle(), w.getProductCount(), List.of())));
			});
		return names;
	}

	private static ProductFilter only(SearchQuery query) {
		return new ProductFilter(null, null, null, query, null, null, null, null, null, null, null, null, null, ProductFilter.Order.GIVEN);
	}

	/** 검색어가 가리키는 작품. 없으면 (캐릭터 이름 등) 찾은 상품에 가장 많이 걸린 작품. */
	private List<Work> relatedWorks(SearchQuery query) {
		Set<Long> ids = new LinkedHashSet<>(query.wholeWorks());
		for (SearchQuery.Token token : query.tokens()) {
			ids.addAll(token.works());
			String work = dictionary.workOfCharacter(TextKeys.normalize(token.text()));
			if (work != null) {
				works.findByNormKey(work).ifPresent(w -> ids.add(w.getId()));
			}
		}
		// "키링"처럼 상품 낱말뿐이면 관련 작품이라고 할 것이 없다.
		if (ids.isEmpty() && !query.tokens().stream().allMatch(SearchQuery.Token::word)) {
			Map<Long, Integer> counts = new LinkedHashMap<>();
			int[] seen = { 0 };
			products.findAll(only(query), PageRequest.of(0, SAMPLE)).forEach(product -> {
				seen[0]++;
				if (product.getWork() != null) {
					counts.merge(product.getWork().getId(), 1, Integer::sum);
				}
			});
			// 여러 작품에 흩어진 이름("레이")이면 관련 작품이라고 할 수 없다.
			counts.entrySet()
				.stream()
				.filter(e -> e.getValue() * 2 >= seen[0])
				.sorted(Map.Entry.<Long, Integer>comparingByValue().reversed())
				.forEach(e -> ids.add(e.getKey()));
		}
		return byProductCount(works.findAllById(ids));
	}

	private static List<Work> byProductCount(Collection<Work> found) {
		return found.stream()
			.filter(w -> w.getProductCount() > 0)
			.sorted((a, b) -> Integer.compare(b.getProductCount(), a.getProductCount()))
			.limit(MAX_WORKS)
			.toList();
	}

	private List<String> terms(SearchQuery query, Work work) {
		List<String> terms = new ArrayList<>();
		CharacterNames.popular(nendoroids.findKoreanNamesByWork(work.getId()), work.getTitle())
			.stream()
			.filter(character -> !overlaps(query, character))
			.limit(MAX_CHARACTERS)
			.forEach(terms::add);
		for (ProductRepository.KindCount kind : products.countKinds(work.getId())) {
			String word = word(kind.getType(), kind.getFigureClass());
			if (word != null && kind.getCount() >= MIN_PRODUCTS && !overlaps(query, word)) {
				String term = work.getTitle().replaceAll("[【】]", "") + " " + word;
				if (!terms.contains(term)) {
					terms.add(term);
				}
			}
		}
		return terms;
	}

	private static boolean overlaps(SearchQuery query, String text) {
		String key = TextKeys.compact(text);
		return query.whole().contains(key) || query.tokens().stream().anyMatch(t -> t.texts().contains(key));
	}

	private static String word(ProductType type, FigureClass figureClass) {
		return switch (type) {
			case FIGURE -> figureClass == null ? null : switch (figureClass) {
				case NENDOROID -> "넨도로이드";
				case SCALE -> "스케일 피규어";
				case PRIZE -> "경품 피규어";
				case POP_UP_PARADE -> "팝업 퍼레이드";
				default -> null;
			};
			case GOODS -> "굿즈";
			case GACHA -> "가챠";
			case CD -> "음반";
			case LP -> "LP";
			default -> null;
		};
	}
}
