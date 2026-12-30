package world.subculture.api.web;

import org.springframework.stereotype.Component;

import world.subculture.api.catalog.Product;
import world.subculture.api.catalog.Work;
import world.subculture.api.crawl.CrawlerRegistry;
import world.subculture.api.web.Dtos.ProductItem;
import world.subculture.api.web.Dtos.SourceRef;
import world.subculture.api.web.Dtos.WorkRef;

/** 상품 엔티티를 응답 형식으로 바꾼다. 작품은 미리 불러온 상태여야 한다. */
@Component
public class ProductItems {

	private final CrawlerRegistry registry;

	public ProductItems(CrawlerRegistry registry) {
		this.registry = registry;
	}

	public ProductItem of(Product p) {
		Work work = p.getWork();
		return new ProductItem(p.getId(), p.getTitle(), p.getType(), p.getType().label(), p.getSubCategory(),
				p.getPrice(), p.getPreviousPrice(), p.getPriceChangedAt(), p.getReleaseMonth(), p.isPreorder(),
				p.getImageUrl(), p.getProductUrl(),
				new SourceRef(p.getSource(), registry.displayName(p.getSource())),
				work != null ? new WorkRef(work.getId(), work.getTitle()) : null, p.getFirstSeenAt(),
				p.getLastSeenAt(), p.getNendoroidNumber(),
				p.getNendoroidNumber() != null || p.getTitle().contains("넨도로이드"),
				p.getFigure() != null ? p.getFigure().getId() : null, p.getMaker(), p.getFigureClass(), p.isSoldOut());
	}

}
