package com.a406.ddib.ticketing.domain.ticket.service;

import com.a406.ddib.ticketing.domain.seat.model.entity.Seat;
import com.a406.ddib.ticketing.domain.seat.model.repository.SeatRepository;
import com.a406.ddib.ticketing.domain.ticket.event.TicketSwappedEvent;
import com.a406.ddib.ticketing.domain.ticket.event.TicketSwappedReservationEvent;
import com.a406.ddib.ticketing.domain.ticket.model.dto.TicketSwapReason;
import com.a406.ddib.ticketing.domain.ticket.model.dto.TicketSwapRequest;
import com.a406.ddib.ticketing.domain.ticket.model.dto.TicketSwapResponse;
import com.a406.ddib.ticketing.domain.ticket.model.entity.Ticket;
import com.a406.ddib.ticketing.domain.ticket.model.entity.TicketHistory;
import com.a406.ddib.ticketing.domain.ticket.model.entity.TicketStatus;
import com.a406.ddib.ticketing.domain.ticket.model.repository.TicketHistoryRepository;
import com.a406.ddib.ticketing.domain.ticket.model.repository.TicketRepository;
import com.a406.ddib.ticketing.domain.ticket.outbox.TicketingOutboxEventPublisher;
import com.a406.ddib.ticketing.global.outbox.event.TicketingEventType;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.LockTimeoutException;
import jakarta.persistence.PessimisticLockException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j // 로깅 기능 활성화 (Lombok)
@Service
@RequiredArgsConstructor
// 두 장의 티켓을 동시에 잠그고, 검증한 뒤, 주인을 맞바꾸는 원자적 작업
public class TicketSwapServiceImpl implements TicketSwapService {

    private final TicketRepository ticketRepository;
    private final TicketHistoryRepository ticketHistoryRepository;
    private final SeatRepository seatRepository;
    private final ObjectMapper objectMapper;
    private final TicketingOutboxEventPublisher ticketingOutboxEventPublisher;

    @Override
    @Transactional
    public TicketSwapResponse swap(TicketSwapRequest request) {
        String correlationId = request.getCorrelationId();

        // correlationId nullable 고려 (MDC에 traceId를 설정)
        if (correlationId != null && !correlationId.isBlank()) {
            MDC.put("traceId", correlationId);
        }

        try {
        // 시작 로그
        logSwapStarted(request);

        // 자기 자신과 교환하려는 경우 차단
        if (request.getTicketIdA().equals(request.getTicketIdB())) {
            return reject(request, TicketSwapReason.ALREADY_TRADED, "동일 티켓으로는 교환할 수 없습니다.");
        }

        try {
            // 데드락 방지: 오름차순 정렬
            List<Long> sortedIds = List.of(request.getTicketIdA(), request.getTicketIdB())
                    .stream()
                    .sorted()
                    .toList();

            // 정렬된 ID 순서대로 락 획득 시도 (비관적 락)
            List<Ticket> lockedTickets = ticketRepository.findAllByIdForUpdate(sortedIds);

            // 두 티켓 존재 여부 확인
            if (lockedTickets.size() != 2) {
                return reject(request, TicketSwapReason.STATE_INVALID, "티켓을 찾을 수 없습니다.");
            }

            Ticket ticketA = lockedTickets.stream()
                    .filter(ticket -> ticket.getId().equals(request.getTicketIdA()))
                    .findFirst()
                    .orElse(null);
            Ticket ticketB = lockedTickets.stream()
                    .filter(ticket -> ticket.getId().equals(request.getTicketIdB()))
                    .findFirst()
                    .orElse(null);

            if (ticketA == null || ticketB == null) {
                return reject(request, TicketSwapReason.STATE_INVALID, "티켓을 찾을 수 없습니다.");
            }

            // 티켓 검증 메서드
            TicketSwapResponse validation = validateSwapable(request, ticketA, ticketB);
            if (validation != null) {
                return validation;
            }

            // 스냅샷 기록을 위한 좌석 정보 조회
            List<Long> seatIds = List.of(ticketA.getSeatId(), ticketB.getSeatId());
            List<Seat> seats = seatRepository.findAllById(seatIds);
            if (seats.size() != 2) {
                return reject(request, TicketSwapReason.STATE_INVALID, "좌석 정보를 찾을 수 없습니다.");
            }

            // Seat 리스트를 Map으로 변환
            Map<Long, Seat> seatMap = seats.stream()
                    .collect(Collectors.toMap(Seat::getId, seat -> seat));
            Seat seatA = seatMap.get(ticketA.getSeatId());
            Seat seatB = seatMap.get(ticketB.getSeatId());

            // 변경 전(Before) 상태 저장
            Long ownerA = ticketA.getOwnerUserId();
            Long ownerB = ticketB.getOwnerUserId();
            Long paymentA = ticketA.getPaymentId();
            Long paymentB = ticketB.getPaymentId();

            // 실제 교환 실행 (DB 정보)
            swapOwnersAndPayments(ticketA, ticketB);

            // 변경 후(After) 상태 저장
            Long afterOwnerA = ticketA.getOwnerUserId();
            Long afterOwnerB = ticketB.getOwnerUserId();
            Long afterPaymentA = ticketA.getPaymentId();
            Long afterPaymentB = ticketB.getPaymentId();

            String snapshotA = buildSwapSnapshot(
                    ownerA,
                    paymentA,
                    ticketA,
                    seatA,
                    afterOwnerA,
                    afterPaymentA,
                    ownerB,
                    paymentB,
                    ticketB,
                    seatB
            );
            String snapshotB = buildSwapSnapshot(
                    ownerB,
                    paymentB,
                    ticketB,
                    seatB,
                    afterOwnerB,
                    afterPaymentB,
                    ownerA,
                    paymentA,
                    ticketA,
                    seatA
            );

            // TicketHistory 엔티티 생성 및 저장
            LocalDateTime swappedAt = LocalDateTime.now();
            TicketHistory historyA = TicketHistory.createSwap(
                    request.getCorrelationId(),
                    ticketA.getId(),
                    ownerA,
                    ownerB,
                    paymentA,
                    paymentB,
                    snapshotA,
                    null,
                    swappedAt
            );
            TicketHistory historyB = TicketHistory.createSwap(
                    request.getCorrelationId(),
                    ticketB.getId(),
                    ownerB,
                    ownerA,
                    paymentB,
                    paymentA,
                    snapshotB,
                    null,
                    swappedAt
            );

            // 티켓 history 테이블에 저장
            ticketHistoryRepository.saveAll(List.of(historyA, historyB));

            // Payment 이벤트 payload 생성
            TicketSwappedEvent ticketSwappedEvent = createTicketSwappedEvent(
                    request.getCorrelationId(),
                    swappedAt,
                    ticketA,
                    ticketB,
                    ownerA,
                    ownerB,
                    paymentA,
                    paymentB
            );

            // 이벤트를 Outbox 테이블에 저장
            ticketingOutboxEventPublisher.publishTicketSwapped(String.valueOf(ticketA.getId()), ticketSwappedEvent);

            // Reservation 이벤트 payload 생성
            TicketSwappedReservationEvent reservationEvent = createReservationTicketSwappedEvent(
                    request.getCorrelationId(),
                    swappedAt,
                    ticketA,
                    ticketB,
                    ownerA,
                    ownerB
            );

            ticketingOutboxEventPublisher.publishReservationTicketSwapped(
                    String.valueOf(ticketA.getId()),
                    reservationEvent
            );

            // 성공 응답 반환 및 로그
            TicketSwapResponse response = TicketSwapResponse.completed(swappedAt);
            logSwapResult(request, response.getResult(), null, response.getSwappedAt());
            return response;
        } catch (PessimisticLockException | LockTimeoutException | PessimisticLockingFailureException ex) {
            return reject(request, TicketSwapReason.LOCK_TIMEOUT, "동시 처리 중 잠금 타임아웃(재시도 필요)");
        }
        } finally {
            // 스레드 풀 오염 방지를 위해 작업 종료 후 반드시 traceId를 제거
            if (correlationId != null && !correlationId.isBlank()) {
                MDC.remove("traceId");
            }
        }
    }

    // Payment 서비스의 스펙에 맞는 이벤트 객체 생성 (Kafka로 전송될 데이터의 틀)
    private TicketSwappedEvent createTicketSwappedEvent(String correlationId,
                                                        LocalDateTime swappedAt,
                                                        Ticket ticketA,
                                                        Ticket ticketB,
                                                        Long beforeOwnerA,
                                                        Long beforeOwnerB,
                                                        Long beforePaymentA,
                                                        Long beforePaymentB) {
        // 재발행 시 동일성을 보장하기 위해 UUID 생성 (멱등성)
        // 이벤트만의 고유 ID
        String eventId = UUID.randomUUID().toString();
        String swapId = null;

        // 기존 correlationId가 "swap-"으로 시작하지 않으면 접두사를 붙여 비즈니스 식별자 생성
        if (correlationId != null && !correlationId.isBlank()) {
            swapId = correlationId.startsWith("swap-")
                ? correlationId
                : "swap-" + correlationId;
        }

        // LocalDateTime을 ISO-8601 형식의 문자열로 변환하여 Paylaod 시간 규격 통일
        String occurredAt = swappedAt != null
                ? swappedAt.atZone(ZoneId.systemDefault()).toInstant().toString()
                : Instant.now().toString();

        // Payment 서비스가 처리할 수 있도록 소유권 이동(From -> To) 정보를 매핑
        TicketSwappedEvent.Mapping mapping = new TicketSwappedEvent.Mapping(
                beforePaymentA,
                beforePaymentB,
                beforeOwnerA,
                beforeOwnerB,
                String.valueOf(ticketA.getSeatId()),
                String.valueOf(ticketB.getSeatId())
        );

        return new TicketSwappedEvent(
                eventId,
                TicketingEventType.TICKET_SWAPPED.code(),
                occurredAt,
                correlationId,
                swapId,
                ticketA.getPerformanceId(),
                ticketA.getPerformanceOptionId(),
                List.of(mapping)
        );
    }

    private TicketSwappedReservationEvent createReservationTicketSwappedEvent(String correlationId,
                                                                              LocalDateTime swappedAt,
                                                                              Ticket ticketA,
                                                                              Ticket ticketB,
                                                                              Long beforeOwnerA,
                                                                              Long beforeOwnerB) {
        String eventId = UUID.randomUUID().toString();
        String swapId = null;
        if (correlationId != null && !correlationId.isBlank()) {
            swapId = correlationId.startsWith("swap-")
                ? correlationId
                : "swap-" + correlationId;
        }

        String occurredAt = swappedAt != null
                ? swappedAt.atZone(ZoneId.systemDefault()).toInstant().toString()
                : Instant.now().toString();

        // 교환된 두 좌석(A, B)의 소유자 변경 정보를 각각 매핑
        TicketSwappedReservationEvent.Mapping mappingA = new TicketSwappedReservationEvent.Mapping(
                String.valueOf(ticketA.getSeatId()),
                beforeOwnerA,
                beforeOwnerB,
                ticketA.getId()
        );
        TicketSwappedReservationEvent.Mapping mappingB = new TicketSwappedReservationEvent.Mapping(
                String.valueOf(ticketB.getSeatId()),
                beforeOwnerB,
                beforeOwnerA,
                ticketB.getId()
        );

        // 공연 정보와 함께 좌석 매핑 리스트(2건)를 담은 이벤트 객체 생성
        return new TicketSwappedReservationEvent(
                eventId,
                TicketingEventType.TICKET_SWAPPED.code(),
                occurredAt,
                correlationId,
                swapId,
                ticketA.getPerformanceId(),
                ticketA.getPerformanceOptionId(),
                List.of(mappingA, mappingB)
        );
    }

    private void logSwapStarted(TicketSwapRequest request) {
        logSwapResult(request, "STARTED", null, null);
    }

    // 실패 응답 생성 및 로깅 헬퍼
    private TicketSwapResponse reject(TicketSwapRequest request, TicketSwapReason reason, String message) {
        TicketSwapResponse response = TicketSwapResponse.rejected(reason, message);
        logSwapResult(request, response.getResult(), reason, response.getSwappedAt());
        return response;
    }

    // 교환 가능 여부 검증
    private TicketSwapResponse validateSwapable(TicketSwapRequest request, Ticket ticketA, Ticket ticketB) {
        if (ticketA.getStatus() != TicketStatus.ISSUED || ticketB.getStatus() != TicketStatus.ISSUED) {
            return reject(request, TicketSwapReason.STATE_INVALID, "교환 불가 상태입니다.");
        }

        if (!ticketA.getPrice().equals(ticketB.getPrice())) {
            return reject(request, TicketSwapReason.PRICE_MISMATCH, "가격 불일치로 교환할 수 없습니다.");
        }

        if (!ticketA.getPerformanceId().equals(ticketB.getPerformanceId())) {
            return reject(request, TicketSwapReason.STATE_INVALID, "공연이 서로 달라 교환할 수 없습니다.");
        }

        if (!ticketA.getPerformanceOptionId().equals(ticketB.getPerformanceOptionId())) {
            return reject(request, TicketSwapReason.STATE_INVALID, "회차가 서로 달라 교환할 수 없습니다.");
        }

        return null;
    }

    // 로그 포맷을 통일하여 ELK 스택이나 로그 파일에서 검색하기 쉽도록 만듦
    private void logSwapResult(TicketSwapRequest request, String result, TicketSwapReason reason,
                               LocalDateTime swappedAt) {
        log.info(
                "ticket swap result. correlationId={}, refSwapRequestId={}, ticketIdA={}, ticketIdB={}, "
                        + "result={}, reason={}, swappedAt={}",
                request.getCorrelationId(),
                request.getRefSwapRequestId(),
                request.getTicketIdA(),
                request.getTicketIdB(),
                result,
                reason != null ? reason.name() : null,
                swappedAt
        );
    }

    // 실제 교환 진행 메서드
    private void swapOwnersAndPayments(Ticket ticketA, Ticket ticketB) {
        Long ownerA = ticketA.getOwnerUserId();
        Long ownerB = ticketB.getOwnerUserId();
        Long paymentA = ticketA.getPaymentId();
        Long paymentB = ticketB.getPaymentId();

        ticketA.updateOwnerUserId(ownerB);
        ticketB.updateOwnerUserId(ownerA);
        ticketA.updatePaymentId(paymentB);
        ticketB.updatePaymentId(paymentA);
    }

    // 상세 스냅샷 JSON 생성
    private String buildSwapSnapshot(Long beforeOwnerId,
                                     Long beforePaymentId,
                                     Ticket selfTicket,
                                     Seat selfSeat,
                                     Long afterOwnerId,
                                     Long afterPaymentId,
                                     Long counterpartyOwnerId,
                                     Long counterpartyPaymentId,
                                     Ticket counterpartyTicket,
                                     Seat counterpartySeat) {
        Map<String, Object> before = new HashMap<>();
        before.put("owner_user_id", beforeOwnerId);
        before.put("payment_id", beforePaymentId);
        before.put("seat_id", selfTicket.getSeatId());
        before.put("seat_label", selfSeat.getSeatLabel());
        before.put("seat_number", selfSeat.getSeatNumber());
        before.put("seat_type", selfTicket.getSeatType());
        before.put("price", selfTicket.getPrice());

        // After: 변경 후 내 정보 (주인과 결제정보가 바뀜)
        Map<String, Object> after = new HashMap<>();
        after.put("owner_user_id", afterOwnerId);
        after.put("payment_id", afterPaymentId);

        // Counterparty: 상대방 티켓 정보 (누구와 바꿨는지)
        Map<String, Object> counterparty = new HashMap<>();
        counterparty.put("ticket_id", counterpartyTicket.getId());
        counterparty.put("owner_user_id", counterpartyOwnerId);
        counterparty.put("payment_id", counterpartyPaymentId);
        counterparty.put("seat_id", counterpartyTicket.getSeatId());
        counterparty.put("seat_label", counterpartySeat.getSeatLabel());
        counterparty.put("seat_number", counterpartySeat.getSeatNumber());
        counterparty.put("seat_type", counterpartyTicket.getSeatType());

        // 전체를 하나의 Map으로 묶음
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("before", before);
        root.put("after", after);
        root.put("counterparty", counterparty);

        try {
            // Map -> JSON String 변환
            return objectMapper.writeValueAsString(root);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("status_snapshot 직렬화 실패", e);
        }
    }
}
