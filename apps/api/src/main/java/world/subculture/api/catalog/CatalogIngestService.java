package world.subculture.api.catalog;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import world.subculture.api.Jobs;
import world.subculture.api.crawl.CrawledProduct;

/** 크롤러가 넘긴 상품을 (source, externalId) 기준으로 넣거나 갱신한다. */
@Service
public class CatalogIngestService {

	private final ProductRepository products;

	private final WorkRepository works;

	private final WorkResolver workResolver;

	private final PricePointRepository pricePoints;

	private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

	private final WorkGenreGuesses genreGuesses;

	public CatalogIngestService(ProductRepository products, WorkRepository works, WorkResolver workResolver,
			PricePointRepository pricePoints, WorkGenreGuesses genreGuesses) {
		this.genreGuesses = genreGuesses;
		this.pricePoints = pricePoints;
		this.products = products;
		this.works = works;
		this.workResolver = workResolver;
	}

	/** @return 저장했으면 true. 작품 연결이 필수인데 맞는 작품이 없어 건너뛰었으면 false */
	@Transactional
	public boolean ingest(String source, CrawledProduct item) {
		Instant now = Instant.now();
		Work work = item.workTitle() != null ? workResolver.findOrCreate(item.workTitle()) : null;
		if (work == null) {
			work = workResolver.matchByProductTitle(item.title()).orElse(null);
		}
		if (work == null && item.requireWork()) {
			// 예전 실행에서 잘못 연결돼 들어온 상품이면 치운다.
			products.findBySourceAndExternalId(source, item.externalId()).ifPresent(stale -> {
				pricePoints.deleteByProductId(stale.getId());
				products.delete(stale);
			});
			return false;
		}
		if (work != null && work.getImageUrl() == null && item.imageUrl() != null) {
			work.setImageUrl(item.imageUrl());
		}
		Product product = products.findBySourceAndExternalId(source, item.externalId())
			.orElseGet(() -> new Product(source, item.externalId(), now));
		YearMonth thisMonth = YearMonth.now(SEOUL);
		ReleaseInfo release = item.type() == ProductType.GACHA ? ReleaseInfo.parseGacha(item.title(), thisMonth)
				: ReleaseInfo.parse(item.title(), thisMonth);
		boolean priceChanged = product.update(truncate(item.title(), 500), item.type(), item.subCategory(),
				realPrice(item.price()), item.imageUrl(), item.productUrl(), work, release, now);
		product.setSoldOut(item.soldOut());
		product.classify(item.maker());
		product = products.save(product);
		if (priceChanged) {
			pricePoints.save(new PricePoint(product.getId(), product.getPrice(), now));
		}
		return true;
	}

	/**
	 * 발매 정보와 가격 이력이 생기기 전에 수집된 상품을 다음 수집을 기다리지 않고 채운다. 한 번 채우면 대상이 없어진다.
	 */
	@EventListener(classes = ApplicationReadyEvent.class, condition = Jobs.ENABLED)
	@Transactional
	public void backfill() {
		pricePoints.seedMissing();
		YearMonth now = YearMonth.now(SEOUL);
		for (Product product : products.findByPreorderIsNull()) {
			product.applyRelease(ReleaseInfo.parse(product.getTitle(), now));
		}
		// 제조사·피규어 분류 규칙은 자주 고치므로, 켤 때마다 상품명에서 다시 읽는다.
		products.findAll().forEach(product -> product.classify(null));
		applyGenreGuesses();
	}

	private void applyGenreGuesses() {
		for (Work work : works.findAll()) {
			work.applyGuessedGenre(genreGuesses.of(work.getNormKey()));
		}
	}

	/** 크롤링이 끝난 뒤: 나중에 생긴 작품에 미분류 상품을 다시 맞춰 보고 작품별 상품 수를 갱신한다. */
	@Transactional
	public void finishCrawl() {
		for (Product orphan : products.findByWorkIsNull()) {
			workResolver.matchByProductTitle(orphan.getTitle()).ifPresent(work -> {
				orphan.setWork(work);
				if (work.getImageUrl() == null) {
					work.setImageUrl(orphan.getImageUrl());
				}
			});
		}
		applyGenreGuesses();
		products.flush();
		works.refreshProductCounts();
	}

	/** 품절·이벤트 상품에 0원이나 1원을 적어 두는 쇼핑몰이 있다. 파는 값이 아니므로 모르는 가격으로 본다. */
	private static Integer realPrice(Integer price) {
		return price != null && price >= 100 ? price : null;
	}

	private static String truncate(String text, int max) {
		return text.length() <= max ? text : text.substring(0, max);
	}
}
