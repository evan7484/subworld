package world.subculture.api.nendoroid;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * 넨도로이드 번호 → 공식 상품 번호 색인 ({@code nendoroid-index.csv}).
 *
 * 구 공식 사이트는 상품 페이지만 남고 목록이 사라져서, 옛 번호의 상품 페이지 주소를 알 방법이 이 색인뿐이다.
 * 공개 저장소 silvershort/NewNendoroidDB(원본 KhoraLee/NendoroidDB)의 번호·상품 번호 대응만 옮긴 것이고,
 * 이름·가격·사진은 여기서 가져오지 않고 공식 페이지에서 직접 읽는다.
 */
@Component
public class NendoroidIndex {

	public record Entry(String number, long productId, Nendoroid.Site site) {
	}

	private final List<Entry> entries;

	public NendoroidIndex() {
		this.entries = load();
	}

	public List<Entry> entries() {
		return entries;
	}

	private static List<Entry> load() {
		Map<String, Entry> byNumber = new LinkedHashMap<>();
		try (BufferedReader reader = new BufferedReader(new InputStreamReader(
				new ClassPathResource("nendoroid-index.csv").getInputStream(), StandardCharsets.UTF_8))) {
			reader.readLine(); // 머리글
			for (String line = reader.readLine(); line != null; line = reader.readLine()) {
				String[] cols = line.split(",");
				if (cols.length == 3 && !cols[0].isBlank()) {
					// 원본에 같은 번호가 두 번 실린 경우가 있어 먼저 나온 것만 쓴다.
					// 번호는 소문자로 통일한다 ("1118-DX" → "1118-dx").
					String number = cols[0].toLowerCase(java.util.Locale.ROOT);
					byNumber.putIfAbsent(number, new Entry(number, Long.parseLong(cols[1]),
							Nendoroid.Site.valueOf(cols[2])));
				}
			}
		}
		catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return new ArrayList<>(byNumber.values());
	}
}
