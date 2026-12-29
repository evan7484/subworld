package world.subculture.api.collection;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FigureRecordRepository extends JpaRepository<FigureRecord, Long> {

	Optional<FigureRecord> findByUserIdAndFigureId(Long userId, Long figureId);

	Page<FigureRecord> findByUserId(Long userId, Pageable pageable);

	void deleteByUserId(Long userId);

}
