package world.subculture.api.nendoroid;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import world.subculture.api.catalog.Product;
import world.subculture.api.catalog.ProductRepository;
import world.subculture.api.catalog.TextKeys;
import world.subculture.api.catalog.Work;
import world.subculture.api.catalog.WorkRepository;

/**
 * 쇼핑몰 상품과 넨도로이드를 번호로 잇는다. 상품에는 번호를 적어 두고(판매처 목록용), 넨도로이드에는 상품명에서 읽은
 * 한글 이름과 작품을 채운다. 성별이 비어 있으면 추정값도 채운다.
 */
@Service
public class NendoroidLinker {

	private record Candidate(ShopTitle title, Product product) {
	}

	/** 깔끔한 표기, 작품이 연결된 상품, 짧은 이름 순으로 고른다. */
	private static final Comparator<Candidate> BEST = Comparator
		.comparing((Candidate c) -> !c.title().clean())
		.thenComparing(c -> c.product().getWork() == null)
		.thenComparing(c -> c.title().nameKo().length())
		.thenComparing(c -> c.product().getId());

	private final ProductRepository products;

	private final NendoroidRepository nendoroids;

	private final GenderGuesses genderGuesses;

	private final KoreanGuesses koreanGuesses;

	private final WorkRepository works;

	public NendoroidLinker(ProductRepository products, NendoroidRepository nendoroids, GenderGuesses genderGuesses,
			KoreanGuesses koreanGuesses, WorkRepository works) {
		this.koreanGuesses = koreanGuesses;
		this.works = works;
		this.genderGuesses = genderGuesses;
		this.products = products;
		this.nendoroids = nendoroids;
	}

	/** @return 한글 이름을 새로 채우거나 바꾼 넨도로이드 수 */
	@Transactional
	public int relink() {
		Map<String, Candidate> bestByNumber = new HashMap<>();
		for (Product product : products.findByTitleContaining("넨도로이드")) {
			Optional<ShopTitle> parsed = ShopTitle.parse(product.getTitle());
			product.setNendoroidNumber(parsed.map(ShopTitle::number).orElse(null));
			parsed.ifPresent(title -> bestByNumber.merge(title.number(), new Candidate(title, product),
					(a, b) -> BEST.compare(a, b) <= 0 ? a : b));
		}
		Map<String, Work> worksByKey = new HashMap<>();
		works.findAll().forEach(work -> worksByKey.put(work.getNormKey(), work));
		int changed = 0;
		List<Nendoroid> all = nendoroids.findAll();
		for (Nendoroid nendoroid : all) {
			nendoroid.applyGuessedGender(genderGuesses.of(nendoroid.getNumber()));
			Candidate best = bestByNumber.get(nendoroid.getNumber());
			boolean matched = best != null
					&& nendoroid.applyMatchedKorean(best.title().nameKo(), best.product().getWork());
			KoreanGuesses.Guess guess = koreanGuesses.of(nendoroid.getNumber());
			Work guessedWork = guess.seriesKo() == null ? null
					: worksByKey.get(TextKeys.normalize(guess.seriesKo()));
			boolean guessed = nendoroid.applyGuessedKorean(guess.nameKo(), guess.seriesKo(), guessedWork);
			if (matched || guessed) {
				changed++;
			}
		}
		return changed;
	}
}
