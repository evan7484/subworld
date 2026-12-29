package world.subculture.api.push;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PushWatchRepository extends JpaRepository<PushWatch, Long> {

	List<PushWatch> findBySubscriptionIdIn(Collection<Long> subscriptionIds);

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("delete from PushWatch w where w.subscriptionId in :ids")
	void deleteOf(@Param("ids") Collection<Long> subscriptionIds);
}
