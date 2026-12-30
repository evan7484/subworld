package world.subculture.api.collection;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NendoroidRecordRepository extends JpaRepository<NendoroidRecord, Long> {

	@Query("select r from NendoroidRecord r join fetch r.nendoroid n left join fetch n.work where r.user.id = :userId and n.number = :number")
	Optional<NendoroidRecord> findOne(@Param("userId") Long userId, @Param("number") String number);

	@Query(value = """
			select r from NendoroidRecord r join fetch r.nendoroid n left join fetch n.work
			where r.user.id = :userId and (:status is null or r.status = :status)
			""",
			countQuery = "select count(r) from NendoroidRecord r where r.user.id = :userId and (:status is null or r.status = :status)")
	Page<NendoroidRecord> findByUser(@Param("userId") Long userId, @Param("status") NendoroidRecord.Status status,
			Pageable pageable);

	@Query("select n.number as number, r.status as status from NendoroidRecord r join r.nendoroid n where r.user.id = :userId and n.number in :numbers")
	List<NumberStatus> findStatuses(@Param("userId") Long userId, @Param("numbers") Collection<String> numbers);

	@Query("""
			select r.status as status, count(r) as kinds, coalesce(sum(r.quantity), 0) as quantity,
			       coalesce(sum(r.pricePaid * r.quantity), 0) as spent
			from NendoroidRecord r where r.user.id = :userId group by r.status
			""")
	List<StatusTotal> totalsByStatus(@Param("userId") Long userId);

	/** 보유한 넨도로이드를 작품(한글이 없으면 일본어 작품명)별로 센다. */
	@Query("""
			select coalesce(n.seriesKo, n.seriesJa) as series, count(r) as owned
			from NendoroidRecord r join r.nendoroid n
			where r.user.id = :userId and r.status = world.subculture.api.collection.NendoroidRecord.Status.OWNED
			  and coalesce(n.seriesKo, n.seriesJa) is not null
			group by coalesce(n.seriesKo, n.seriesJa) order by count(r) desc
			""")
	List<SeriesOwned> ownedBySeries(@Param("userId") Long userId, Pageable pageable);

	void deleteByUserId(Long userId);

	interface NumberStatus {
		String getNumber();

		NendoroidRecord.Status getStatus();
	}

	interface StatusTotal {
		NendoroidRecord.Status getStatus();

		long getKinds();

		long getQuantity();

		long getSpent();
	}

	interface SeriesOwned {
		String getSeries();

		long getOwned();
	}

	@Query("select new world.subculture.api.collection.UserRecords(r.user.id, count(r), max(r.updatedAt)) "
			+ "from NendoroidRecord r where r.user.id in :ids group by r.user.id")
	List<UserRecords> countByUsers(@Param("ids") Collection<Long> ids);

	@Query("select distinct r.user.id from NendoroidRecord r where r.updatedAt >= :since")
	List<Long> findActiveUserIds(@Param("since") Instant since);
}
