package world.subculture.api.catalog;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WorkRepository extends JpaRepository<Work, Long> {

	Optional<Work> findByNormKey(String normKey);

	@Query("select w from Work w where w.productCount > 0 and (:q is null or lower(w.title) like :q)")
	Page<Work> search(@Param("q") String likePattern, Pageable pageable);

	@Query("select w.title from Work w where w.productCount > 0 order by w.productCount desc, w.id asc")
	List<String> findTitlesByPopularity(Pageable pageable);

	@Modifying
	@Query("update Work w set w.productCount = (select count(p) from Product p where p.work = w)")
	void refreshProductCounts();
}
