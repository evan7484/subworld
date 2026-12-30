package world.subculture.api.web;

import java.time.Instant;
import java.util.List;

import world.subculture.api.catalog.ProductType;
import world.subculture.api.catalog.FigureClass;
import world.subculture.api.catalog.Work;
import world.subculture.api.catalog.WorkGenre;

public final class Dtos {

	private Dtos() {
	}

	/**
	 * @param genre 장르 대분류. 아직 정하지 않았으면 null
	 * @param genreGuessed 장르가 작품명으로 추정한 값이고 관리자가 아직 확인하지 않았는지
	 */
	public record WorkSummary(Long id, String title, String imageUrl, int productCount, WorkGenre genre,
			boolean genreGuessed) {

		static WorkSummary of(Work work) {
			return new WorkSummary(work.getId(), work.getTitle(), work.getImageUrl(), work.getProductCount(),
					work.getGenre(), work.isGenreGuessed());
		}
	}

	/** 필터의 선택지 하나. */
	public record Option(String value, String label, long count) {
	}

	/** 상품 목록 필터에 쓸 선택지: 지금 조건(작품·종류)에 상품이 있는 제조사와 쇼핑몰. */
	public record Facets(List<Option> makers, List<Option> sources) {
	}

	public record TypeCount(ProductType type, String label, long count) {
	}

	/** @param imageManual 대표 사진을 관리자가 골랐는지 */
	public record WorkDetail(Long id, String title, String imageUrl, int productCount, WorkGenre genre,
			boolean genreGuessed, boolean imageManual, List<TypeCount> types) {
	}

	public record WorkRef(Long id, String title) {
	}

	public record SourceRef(String id, String name) {
	}

	/**
	 * @param nendoroidNumber 넨도로이드 도감의 번호. 상품명에서 번호를 찾았을 때만 있다
	 * @param nendoroid 넨도로이드 상품인지 (번호 없는 넨도로이드 돌·부품 포함)
	 * @param figureId 이 상품이 속한 피규어 묶음. 피규어가 아니거나 넨도로이드면 null
	 * @param maker 제조사. 알 수 없으면 null
	 * @param soldOut 품절인지. 알 수 없으면 false
	 * @param figureClass 피규어의 대분류. 피규어가 아니거나 가릴 수 없으면 null
	 */
	public record ProductItem(Long id, String title, ProductType type, String typeLabel, String subCategory,
			Integer price, Integer previousPrice, Instant priceChangedAt, String releaseMonth, boolean preorder,
			String imageUrl, String productUrl, SourceRef source, WorkRef work, Instant firstSeenAt,
			Instant lastSeenAt, String nendoroidNumber, boolean nendoroid, Long figureId,
			String maker, FigureClass figureClass, boolean soldOut) {
	}

	public record PriceRecord(int price, Instant at) {
	}

	/**
	 * @param prices 가격이 바뀐 시점들, 오래된 순
	 * @param views 조회수
	 */
	public record ProductDetail(ProductItem product, List<PriceRecord> prices, long views) {
	}

	public record ReleaseMonth(String month, long count) {
	}
}
