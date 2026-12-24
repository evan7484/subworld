package world.subculture.api.nendoroid;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * @param syncWithCrawl true면 매일 크롤링 뒤에 새 번호를 확인한다
 * @param maxPerRun 한 번 실행에서 새로 읽을 상품 페이지 수 상한. 0이면 전부 (전체는 요청 간격 때문에 한 시간 넘게 걸린다)
 * @param listPages 새 번호를 찾으려고 읽을 공식 목록 쪽수 (한 쪽에 60개)
 */
@ConfigurationProperties("nendoroid")
public record NendoroidProperties(@DefaultValue("true") boolean syncWithCrawl, @DefaultValue("0") int maxPerRun,
		@DefaultValue("6") int listPages) {
}
