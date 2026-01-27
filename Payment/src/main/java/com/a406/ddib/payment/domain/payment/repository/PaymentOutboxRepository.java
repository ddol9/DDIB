package com.a406.ddib.payment.domain.payment.repository;

import com.a406.ddib.payment.domain.payment.entity.PaymentOutbox;
import com.a406.ddib.payment.domain.payment.event.OutboxStatus;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PaymentOutboxRepository extends JpaRepository<PaymentOutbox, Long> {

	@Modifying
	@Query("""
		UPDATE PaymentOutbox o
		SET o.status = 'PROCESSING',
		    o.claimedBy = :instanceId,
		    o.claimedAt = :now
		WHERE o.id IN (
		    SELECT sub.id FROM PaymentOutbox sub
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
		SELECT o FROM PaymentOutbox o
		WHERE o.status = 'PROCESSING' AND o.claimedBy = :instanceId
		ORDER BY o.createdAt ASC
		""")
	List<PaymentOutbox> findClaimedEvents(@Param("instanceId") String instanceId);

	@Modifying
	@Query("""
		DELETE FROM PaymentOutbox o
		WHERE o.status = 'SENT' AND o.sentAt < :threshold
		""")
	int deleteSentEventsBefore(@Param("threshold") Instant threshold);

	@Query("SELECT COUNT(o) FROM PaymentOutbox o WHERE o.status = :status")
	long countByStatus(@Param("status") OutboxStatus status);
}
