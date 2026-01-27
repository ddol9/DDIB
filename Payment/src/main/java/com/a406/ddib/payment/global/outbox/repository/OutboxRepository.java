package com.a406.ddib.payment.global.outbox.repository;

import com.a406.ddib.payment.global.outbox.OutboxStatus;
import com.a406.ddib.payment.global.outbox.entity.Outbox;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OutboxRepository extends JpaRepository<Outbox, Long> {

	@Modifying
	@Query("""
		UPDATE Outbox o
		SET o.status = 'PROCESSING',
		    o.claimedBy = :instanceId,
		    o.claimedAt = :now
		WHERE o.id IN (
		    SELECT sub.id FROM Outbox sub
		    WHERE sub.status = 'PENDING'
		       OR (sub.status = 'PROCESSING' AND sub.claimedAt < :expiredTime)
		    ORDER BY sub.createdAt ASC
		    LIMIT :limit
		)
		""")
	int claimPendingEvents(
		@Param("instanceId") String instanceId,
		@Param("now") Instant now,
		@Param("expiredTime") Instant expiredTime,
		@Param("limit") int limit
	);

	@Query("""
		SELECT o FROM Outbox o
		WHERE o.status = 'PROCESSING' AND o.claimedBy = :instanceId
		ORDER BY o.createdAt ASC
		""")
	List<Outbox> findClaimedEvents(@Param("instanceId") String instanceId);

	@Modifying
	@Query("""
		DELETE FROM Outbox o
		WHERE o.status = 'SENT' AND o.sentAt < :threshold
		""")
	int deleteSentEventsBefore(@Param("threshold") Instant threshold);

	@Query("SELECT COUNT(o) FROM Outbox o WHERE o.status = :status")
	long countByStatus(@Param("status") OutboxStatus status);
}
