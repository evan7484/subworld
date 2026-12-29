package world.subculture.api.catalog;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * @param workAliases 쇼핑몰마다 표기가 달라 자동으로는 못 맞추는 작품명 ("봇치더락" → "봇치 더 록!")
 * @param notWorks 쇼핑몰이 작품 자리에 적지만 작품이 아닌 이름 (제조사, "기타")
 */
@ConfigurationProperties("catalog")
public record CatalogProperties(@DefaultValue List<WorkAlias> workAliases, @DefaultValue List<String> notWorks) {

	/**
	 * @param title 대표 작품명
	 * @param aliases 같은 작품을 가리키는 다른 표기
	 */
	public record WorkAlias(String title, @DefaultValue List<String> aliases) {
	}
}
