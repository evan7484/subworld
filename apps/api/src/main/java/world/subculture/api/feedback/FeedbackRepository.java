package world.subculture.api.feedback;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {

	Page<Feedback> findByDone(boolean done, Pageable pageable);

	long countByDone(boolean done);

	/** 같은 상품에 같은 이유로 들어온, 아직 처리하지 않은 신고가 있는지. */
	boolean existsByDoneFalseAndProductIdAndReasonAndMessageIsNull(Long productId, Feedback.Reason reason);
}
