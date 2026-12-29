package world.subculture.api.catalog;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

/**
 * 상품을 작품에 연결한다. 쇼핑몰이 작품명을 알려주면 그 이름으로 찾거나 만들고,
 * 모르면 상품명 안에 이미 아는 작품명이 들어 있는지 본다.
 */
@Component
public class WorkResolver {

	/** 너무 짧은 작품명은 상품명에 우연히 포함되기 쉬워 제목 매칭에서 뺀다. */
	static final int MIN_MATCH_KEY_LENGTH = 3;

	/** "건담 시리즈", "고질라 시리즈"처럼 쇼핑몰 분류에만 붙는 꼬리말. */
	private static final Pattern SERIES_SUFFIX = Pattern.compile("\\s*시리즈\\s*$");

	private final WorkRepository works;

	/** 다른 표기의 키 → 대표 작품명 */
	private final Map<String, String> canonicalTitleByAliasKey = new HashMap<>();

	private final Set<String> notWorkKeys = new HashSet<>();

	private volatile List<WorkKey> matchIndex;

	public WorkResolver(WorkRepository works, CatalogProperties properties) {
		this.works = works;
		for (CatalogProperties.WorkAlias alias : properties.workAliases()) {
			for (String other : alias.aliases()) {
				canonicalTitleByAliasKey.put(TextKeys.normalize(other), alias.title());
			}
		}
		properties.notWorks().forEach(name -> notWorkKeys.add(TextKeys.normalize(name)));
	}

	boolean isNotWork(String normKey) {
		return notWorkKeys.contains(normKey);
	}

	/** 다른 표기의 키 → 대표 작품명 */
	Map<String, String> aliases() {
		return canonicalTitleByAliasKey;
	}

	/** 작품을 지우거나 합친 뒤에 부른다. */
	void forgetIndex() {
		matchIndex = null;
	}

	/** @return 작품명이 글자·숫자를 하나도 담고 있지 않거나 작품이 아닌 이름(제조사)이면 null */
	public Work findOrCreate(String workTitle) {
		String title = SERIES_SUFFIX.matcher(workTitle.strip()).replaceFirst("");
		title = canonicalTitleByAliasKey.getOrDefault(TextKeys.normalize(title), title);
		String key = TextKeys.normalize(title);
		if (key.isEmpty() || notWorkKeys.contains(key)) {
			return null;
		}
		Optional<Work> exact = works.findByNormKey(key);
		if (exact.isPresent()) {
			return exact.get();
		}
		// "주술회전 사멸회유", "에반게리온 신극장판"처럼 시즌·부제가 붙은 표기는 이미 아는 작품으로 모은다.
		for (WorkKey candidate : index()) {
			if (!candidate.alias() && key.startsWith(candidate.key())) {
				Optional<Work> known = load(candidate);
				if (known.isPresent()) {
					return known.get();
				}
			}
		}
		Work created = works.save(new Work(title, key));
		matchIndex = null;
		return created;
	}

	public Optional<Work> matchByProductTitle(String productTitle) {
		TextKeys.Words words = TextKeys.words(productTitle);
		for (WorkKey candidate : index()) {
			if (words.contains(candidate.key())) {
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

	/**
	 * 작품의 키와 그 작품의 다른 표기 키를 함께 담는다.
	 * 긴 키부터 본다: "BanG Dream! It's MyGO!!!!!"가 "BanG Dream!"보다 먼저 맞아야 한다.
	 */
	private List<WorkKey> index() {
		List<WorkKey> current = matchIndex;
		if (current == null) {
			List<WorkKey> keys = new ArrayList<>();
			Map<String, Long> idByKey = new HashMap<>();
			for (Work work : works.findAll()) {
				idByKey.put(work.getNormKey(), work.getId());
				keys.add(new WorkKey(work.getId(), work.getNormKey(), false));
			}
			canonicalTitleByAliasKey.forEach((aliasKey, title) -> {
				Long id = idByKey.get(TextKeys.normalize(title));
				if (id != null) {
					keys.add(new WorkKey(id, aliasKey, true));
				}
			});
			current = keys.stream()
				// 두 글자 작품명은 다른 말과 겹치기 쉬워 빼되, 설정에 직접 적은 것("은혼")은 쓴다.
				.filter(k -> k.alias() || k.key().length() >= MIN_MATCH_KEY_LENGTH)
				.sorted(Comparator.comparingInt((WorkKey k) -> k.key().length()).reversed())
				.toList();
			matchIndex = current;
		}
		return current;
	}

	private record WorkKey(Long workId, String key, boolean alias) {
	}
}
