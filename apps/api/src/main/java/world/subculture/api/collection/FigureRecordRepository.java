package world.subculture.api.collection;

import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Collection;
import java.time.Instant;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FigureRecordRepository extends JpaRepository<FigureRecord, Long> {

	Optional<FigureRecord> findByUserIdAndFigureId(Long userId, Long figureId);

	Page<FigureRecord> findByUserId(Long userId, Pageable pageable);

	long countByUserId(Long userId);

	void deleteByUserId(Long userId);

	@Query("select new world.subculture.api.collection.UserRecords(r.user.id, count(r), max(r.updatedAt)) "
			+ "from FigureRecord r where r.user.id in :ids group by r.user.id")
	List<UserRecords> countByUsers(@Param("ids") Collection<Long> ids);

	@Query("select distinct r.user.id from FigureRecord r where r.updatedAt >= :since")
	List<Long> findActiveUserIds(@Param("since") Instant since);
}
