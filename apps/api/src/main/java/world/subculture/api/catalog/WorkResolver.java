package world.subculture.api.catalog;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;

/**
 * 상품을 작품에 연결한다. 쇼핑몰이 작품명을 알려주면 그 이름으로 찾거나 만들고,
 * 모르면 상품명 안에 이미 아는 작품명이 들어 있는지 본다.
 */
@Component
public class WorkResolver {

	/** 너무 짧은 작품명은 상품명에 우연히 포함되기 쉬워 제목 매칭에서 뺀다. */
	static final int MIN_MATCH_KEY_LENGTH = 3;

	private final WorkRepository works;

	private volatile List<WorkKey> matchIndex;

	public WorkResolver(WorkRepository works) {
		this.works = works;
	}

	/** @return 작품명이 글자·숫자를 하나도 담고 있지 않으면 null */
	public Work findOrCreate(String workTitle) {
		String key = TextKeys.normalize(workTitle);
		if (key.isEmpty()) {
			return null;
		}
		Optional<Work> exact = works.findByNormKey(key);
		if (exact.isPresent()) {
			return exact.get();
		}
		// "주술회전 사멸회유", "에반게리온 신극장판"처럼 시즌·부제가 붙은 표기는 이미 아는 작품으로 모은다.
		for (WorkKey candidate : index()) {
			if (key.startsWith(candidate.key())) {
				Optional<Work> known = load(candidate);
				if (known.isPresent()) {
					return known.get();
				}
			}
		}
		Work created = works.save(new Work(workTitle.strip(), key));
		matchIndex = null;
		return created;
	}

	public Optional<Work> matchByProductTitle(String productTitle) {
		String haystack = TextKeys.normalize(productTitle);
		for (WorkKey candidate : index()) {
			if (haystack.contains(candidate.key())) {
				Optional<Work> known = load(candidate);
				if (known.isPresent()) {
					return known;
				}
			}
		}
		return Optional.empty();
	}

	/** 색인에 있던 작품이 그새 지워졌으면 색인을 버려 다음 조회 때 다시 만들게 한다. */
	private Optional<Work> load(WorkKey candidate) {
		Optional<Work> work = works.findById(candidate.workId());
		if (work.isEmpty()) {
			matchIndex = null;
		}
		return work;
	}

	/** 긴 키부터 본다: "BanG Dream! It's MyGO!!!!!"가 "BanG Dream!"보다 먼저 맞아야 한다. */
	private List<WorkKey> index() {
		List<WorkKey> current = matchIndex;
		if (current == null) {
			current = works.findAll().stream()
				.filter(w -> w.getNormKey().length() >= MIN_MATCH_KEY_LENGTH)
				.map(w -> new WorkKey(w.getId(), w.getNormKey()))
				.sorted(Comparator.comparingInt((WorkKey k) -> k.key().length()).reversed())
				.toList();
			matchIndex = current;
		}
		return current;
	}

	private record WorkKey(Long workId, String key) {
	}
}
