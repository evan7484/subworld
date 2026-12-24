package world.subculture.api.nendoroid;

/**
 * 공식 상품 페이지에서 읽은 내용.
 *
 * @param number 페이지에 적힌 넨도로이드 번호. 구 사이트 페이지에는 없어 null
 * @param releaseMonth "2007-10" 형식. 못 읽었으면 null
 */
public record OfficialProduct(String number, String name, String series, Integer priceYen, String releaseMonth,
		String rerelease, String sculptor, String imageUrl) {
}
