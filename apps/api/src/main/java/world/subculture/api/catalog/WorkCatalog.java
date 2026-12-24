package world.subculture.api.catalog;

import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

/** 검색 API 소스가 검색어로 쓸 작품명을 내준다. */
@Component
public class WorkCatalog {

	private final WorkRepository works;

	public WorkCatalog(WorkRepository works) {
		this.works = works;
	}

	/** 상품이 많은 순으로 작품명 최대 limit개. */
	public List<String> popularTitles(int limit) {
		return limit <= 0 ? List.of() : works.findTitlesByPopularity(PageRequest.of(0, limit));
	}
}
