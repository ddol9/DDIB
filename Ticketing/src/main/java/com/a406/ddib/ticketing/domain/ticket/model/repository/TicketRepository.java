package com.a406.ddib.ticketing.domain.ticket.model.repository;

import com.a406.ddib.ticketing.domain.ticket.model.entity.Ticket;
import com.a406.ddib.ticketing.domain.ticket.model.entity.TicketStatus;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    // 단건 락 조회
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Ticket t where t.id = :id")
    Optional<Ticket> findByIdForUpdate(@Param("id") Long id);

    // 다건 락 조회 - 교환 로직에서 사용
    // 여러 ID를 한 번에 조회하면서 동시에 락
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Ticket t where t.id in :ids order by t.id asc")
    List<Ticket> findAllByIdForUpdate(@Param("ids") List<Long> ids);

    boolean existsByPerformanceIdAndSeatIdAndStatusIn(Long performanceId, Long seatId, Collection<TicketStatus> statuses);

    List<Ticket> findAllByPaymentId(Long paymentId);

    List<Ticket> findAllByPerformanceOptionIdAndStatus(Long performanceOptionId, TicketStatus status);

    @Query(
            value = "select t.id as ticketId, t.status as status, t.price as price, "
                    + "t.seatId as seatId, s.seatLabel as seatLabel, s.seatNumber as seatNumber, "
                    + "t.performanceId as performanceId, t.performanceOptionId as optionId, "
                    + "p.title as performanceTitle, p.performanceImg as performanceImg, po.startAt as optionStartAt, "
                    + "t.createdAt as issuedAt "
                    + "from Ticket t "
                    + "join Seat s on s.id = t.seatId "
                    + "join Performance p on p.id = t.performanceId "
                    + "join PerformanceOption po on po.id = t.performanceOptionId "
                    + "where t.ownerUserId = :ownerUserId "
                    + "and (:status is null or t.status = :status) "
                    + "and (:performanceId is null or t.performanceId = :performanceId) "
                    + "and (:optionId is null or t.performanceOptionId = :optionId)",
            countQuery = "select count(t) from Ticket t "
                    + "where t.ownerUserId = :ownerUserId "
                    + "and (:status is null or t.status = :status) "
                    + "and (:performanceId is null or t.performanceId = :performanceId) "
                    + "and (:optionId is null or t.performanceOptionId = :optionId)"
    )
    Page<TicketSummaryView> findMyTickets(
            @Param("ownerUserId") Long ownerUserId,
            @Param("status") TicketStatus status,
            @Param("performanceId") Long performanceId,
            @Param("optionId") Long optionId,
            Pageable pageable
    );

    @Query(
            "select t.id as ticketId, t.status as status, t.price as price, t.paymentId as paymentId, "
                    + "t.seatId as seatId, s.seatLabel as seatLabel, s.seatNumber as seatNumber, "
                    + "t.seatType as seatType, t.performanceId as performanceId, "
                    + "p.title as performanceTitle, p.performanceImg as performanceImg, p.startDate as performanceStartDate, "
                    + "p.endDate as performanceEndDate, t.performanceOptionId as optionId, "
                    + "po.startAt as optionStartAt, v.name as venueName, v.address as venueAddress, "
                    + "t.createdAt as issuedAt "
                    + "from Ticket t "
                    + "join Seat s on s.id = t.seatId "
                    + "join Performance p on p.id = t.performanceId "
                    + "join PerformanceOption po on po.id = t.performanceOptionId "
                    + "join p.venue v "
                    + "where t.id = :ticketId and t.ownerUserId = :ownerUserId"
    )
    Optional<TicketDetailView> findMyTicketDetail(
            @Param("ticketId") Long ticketId,
            @Param("ownerUserId") Long ownerUserId
    );

    @Query(
            value = "select t.id as ticketId, t.status as status, t.price as price, "
                    + "t.seatId as seatId, s.seatLabel as seatLabel, s.seatNumber as seatNumber, "
                    + "t.performanceId as performanceId, t.performanceOptionId as optionId, "
                    + "p.title as performanceTitle, p.performanceImg as performanceImg, po.startAt as optionStartAt, "
                    + "t.createdAt as issuedAt "
                    + "from Ticket t "
                    + "join Seat s on s.id = t.seatId "
                    + "join Performance p on p.id = t.performanceId "
                    + "join PerformanceOption po on po.id = t.performanceOptionId "
                    + "where t.ownerUserId = :ownerUserId "
                    + "and (:status is null or t.status = :status) "
                    + "and ((:upcoming = true and po.startAt >= :now) "
                    + "or (:upcoming = false and po.startAt < :now))",
            countQuery = "select count(t) from Ticket t "
                    + "where t.ownerUserId = :ownerUserId "
                    + "and (:status is null or t.status = :status) "
                    + "and ((:upcoming = true and t.performanceOptionId in "
                    + "(select po1.id from PerformanceOption po1 where po1.startAt >= :now)) "
                    + "or (:upcoming = false and t.performanceOptionId in "
                    + "(select po2.id from PerformanceOption po2 where po2.startAt < :now)))"
    )
    Page<TicketSummaryView> findMyTicketsByPerformanceStatus(
            @Param("ownerUserId") Long ownerUserId,
            @Param("status") TicketStatus status,
            @Param("upcoming") boolean upcoming,
            @Param("now") LocalDateTime now,
            Pageable pageable
    );
}
