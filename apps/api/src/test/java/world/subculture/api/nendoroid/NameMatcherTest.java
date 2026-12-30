package world.subculture.api.nendoroid;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class NameMatcherTest {

	private static Nendoroid nendoroid(String number, String name, String series) {
		Nendoroid n = new Nendoroid(number, 1, Nendoroid.Site.COM);
		n.applyOfficial(new OfficialProduct(null, "ねんどろいど " + number, null, null, null, null, null, null), java.time.Instant.now());
		n.editKorean(name, series, null);
		return n;
	}

	private final NendoroidRepository repository = Mockito.mock(NendoroidRepository.class);

	private final NameMatcher matcher = new NameMatcher(repository);

	private List<String> find(String title) {
		return matcher.find(title).stream().map(Nendoroid::getNumber).toList();
	}

	@Test
	void picksTheClosestName() {
		Nendoroid basic = nendoroid("2069", "고토 히토리", "봇치 더 록!");
		Mockito.when(repository.findAllWithWork())
			.thenReturn(List.of(basic, nendoroid("2821", "고토 히토리 트레이닝복 Ver.", "봇치 더 록!"),
					nendoroid("2243", "야마다 료", "봇치 더 록!"), nendoroid("959", "렌", "소드 아트 온라인")));
		Mockito.when(repository.findByNumber("2069")).thenReturn(java.util.Optional.of(basic));

		assertThat(find("[굿스마일코리아 공식] 봇치더록 넨도로이드 고토히토리 트레이닝복 버전 (27년 3월 발매)")).startsWith("2821", "2069");
		assertThat(find("넨도로이드 고토 히토리")).startsWith("2069");
		assertThat(find("넨도로이드 No.2069 아무 이름")).containsExactly("2069");
		assertThat(find("소드 아트 온라인 넨도로이드 렌")).containsExactly("959");
		assertThat(find("넨도로이드 카가미네렌")).isEmpty();
		assertThat(find("배송비 결제창")).isEmpty();
	}
}
