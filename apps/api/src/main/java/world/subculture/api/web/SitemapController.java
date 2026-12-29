package world.subculture.api.web;

import java.util.List;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import world.subculture.api.catalog.WorkRepository;
import world.subculture.api.figure.FigureRepository;
import world.subculture.api.nendoroid.NendoroidRepository;

/** 검색 엔진에 알릴 화면의 목록. */
@RestController
public class SitemapController {

	private final WorkRepository works;

	private final NendoroidRepository nendoroids;

	private final FigureRepository figures;

	public SitemapController(WorkRepository works, NendoroidRepository nendoroids, FigureRepository figures) {
		this.works = works;
		this.nendoroids = nendoroids;
		this.figures = figures;
	}

	/** @param figures 여러 쇼핑몰에서 파는 피규어만. 나머지까지 넣으면 수만 개라 검색 로봇이 무료 한도를 다 쓴다 */
	public record Sitemap(List<Long> works, List<String> nendoroids, List<Long> figures) {
	}

	@GetMapping("/api/sitemap")
	@Transactional(readOnly = true)
	public Sitemap sitemap() {
		return new Sitemap(works.findListedIds(), nendoroids.findAllNumbers(), figures.findComparableIds());
	}
}
