package world.subculture.api.catalog;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import world.subculture.api.Jobs;
import world.subculture.api.figure.FigureLinker;
import world.subculture.api.figure.FigureRepository;
import world.subculture.api.nendoroid.NendoroidLinker;
import world.subculture.api.nendoroid.NendoroidRepository;

/**
 * 작품 별칭이나 "작품이 아닌 이름"을 설정에 추가했을 때, 그 전에 만들어진 작품을 켤 때 정리한다. 별칭으로 만들어진
 * 작품은 대표 작품에 합치고, 작품이 아닌 것은 지운다. 정리할 것이 없으면 아무것도 하지 않는다.
 */
@Service
public class WorkCleanup {

	private static final Logger log = LoggerFactory.getLogger(WorkCleanup.class);

	private final WorkRepository works;

	private final WorkResolver resolver;

	private final ProductRepository products;

	private final FigureRepository figures;

	private final NendoroidRepository nendoroids;

	private final CatalogIngestService ingest;

	private final NendoroidLinker nendoroidLinker;

	private final FigureLinker figureLinker;

	public WorkCleanup(WorkRepository works, WorkResolver resolver, ProductRepository products,
			FigureRepository figures, NendoroidRepository nendoroids, CatalogIngestService ingest,
			NendoroidLinker nendoroidLinker, FigureLinker figureLinker) {
		this.works = works;
		this.resolver = resolver;
		this.products = products;
		this.figures = figures;
		this.nendoroids = nendoroids;
		this.ingest = ingest;
		this.nendoroidLinker = nendoroidLinker;
		this.figureLinker = figureLinker;
	}

	/** 대표 사진 고르기와 피규어 묶기보다 먼저 돈다. */
	@EventListener(classes = ApplicationReadyEvent.class, condition = Jobs.ENABLED)
	@Order(Ordered.HIGHEST_PRECEDENCE)
	@Transactional
	public void run() {
		int merged = 0;
		for (Map.Entry<String, String> alias : resolver.aliases().entrySet()) {
			String key = TextKeys.normalize(alias.getValue());
			Optional<Work> from = alias.getKey().equals(key) ? Optional.empty() : works.findByNormKey(alias.getKey());
			if (from.isEmpty()) {
				continue;
			}
			Optional<Work> into = works.findByNormKey(key);
			if (into.isPresent()) {
				into.get().inheritManual(from.get());
				replace(from.get(), into.get());
			}
			else {
				from.get().rename(alias.getValue(), key);
				nendoroids.findByWork(from.get()).forEach(n -> n.replaceWork(from.get()));
				works.flush();
			}
			merged++;
		}
		List<Work> notWorks = works.findAll().stream().filter(w -> resolver.isNotWork(w.getNormKey())).toList();
		notWorks.forEach(work -> replace(work, null));
		if (merged == 0 && notWorks.isEmpty()) {
			return;
		}
		resolver.forgetIndex();
		// 작품을 잃은 상품은 상품명으로 다시 맞추고, 도감도 그 결과로 다시 잇는다.
		ingest.finishCrawl();
		nendoroidLinker.relink();
		figureLinker.relink();
		log.info("작품 정리: 다른 표기 {}개를 합치고, 작품이 아닌 {}개를 지움", merged, notWorks.size());
	}

	private void replace(Work from, Work into) {
		nendoroids.findByWork(from).forEach(n -> n.replaceWork(into));
		products.moveWork(from, into);
		figures.moveWork(from, into);
		works.delete(from);
		works.flush();
	}
}
