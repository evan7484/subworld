package world.subculture.api.web;

import java.time.Instant;
import java.util.List;

import world.subculture.api.catalog.ProductType;
import world.subculture.api.catalog.Work;

public final class Dtos {

	private Dtos() {
	}

	public record WorkSummary(Long id, String title, String imageUrl, int productCount) {

		static WorkSummary of(Work work) {
			return new WorkSummary(work.getId(), work.getTitle(), work.getImageUrl(), work.getProductCount());
		}
	}

	public record TypeCount(ProductType type, String label, long count) {
	}

	public record WorkDetail(Long id, String title, String imageUrl, int productCount, List<TypeCount> types) {
	}

	public record WorkRef(Long id, String title) {
	}

	public record SourceRef(String id, String name) {
	}

	public record ProductItem(Long id, String title, ProductType type, String typeLabel, String subCategory,
			Integer price, Integer previousPrice, Instant priceChangedAt, String releaseMonth, boolean preorder,
			String imageUrl, String productUrl, SourceRef source, WorkRef work, Instant firstSeenAt,
			Instant lastSeenAt) {
	}

	public record PriceRecord(int price, Instant at) {
	}

	/** @param prices 가격이 바뀐 시점들, 오래된 순 */
	public record ProductDetail(ProductItem product, List<PriceRecord> prices) {
	}

	public record ReleaseMonth(String month, long count) {
	}
}
