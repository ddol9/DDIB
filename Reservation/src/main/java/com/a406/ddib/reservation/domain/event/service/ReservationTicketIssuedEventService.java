package com.a406.ddib.reservation.domain.event.service;

import com.a406.ddib.reservation.domain.event.dto.TicketIssuedEvent;
import com.a406.ddib.reservation.domain.event.entity.ProcessedEvent;
import com.a406.ddib.reservation.domain.event.repository.ProcessedEventRepository;
import com.a406.ddib.reservation.domain.reservation.entity.Reservation;
import com.a406.ddib.reservation.domain.reservation.repository.ReservationRepository;
import com.a406.ddib.reservation.domain.reservation.util.ReservationNoGenerator;
import jakarta.persistence.EntityExistsException;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Optional;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReservationTicketIssuedEventService {

    private static final String EVENT_TYPE_TICKET_ISSUED = "TICKET_ISSUED";
    private static final String STATUS_ISSUED = "ISSUED";
    private static final int RESERVATION_NO_RETRY_MAX = 3;
    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final Pattern OFFSET_PATTERN = Pattern.compile(".*([+-]\\d{2}:\\d{2}|Z)$");

    private final ReservationRepository reservationRepository;
    private final ProcessedEventRepository processedEventRepository;

    @Transactional
    public void handle(TicketIssuedEvent event) {
        if (event == null) {
            log.warn("ticket issued event is null");
            return;
        }

        String eventId = event.eventId();
        if (eventId == null || eventId.isBlank()) {
            log.warn("ticket issued eventId is blank. traceId={}", event.traceId());
            return;
        }

        if (!EVENT_TYPE_TICKET_ISSUED.equals(event.eventType())) {
            log.warn("ticket issued eventType mismatch. eventId={}, eventType={}", eventId, event.eventType());
            return;
        }

        if (hasMissingRequiredFields(event)) {
            log.warn("ticket issued missing required fields. eventId={}", eventId);
            return;
        }

        LocalDateTime startAt = parseKstOrNull(event.performanceStartAt(), "performanceStartAt", eventId);
        LocalDateTime endAt = parseKstOrNull(event.performanceEndAt(), "performanceEndAt", eventId);
        if (startAt == null || endAt == null) {
            return;
        }

        // 멱등성 체크: 이미 처리된 이벤트인지 ProcessedEvent 테이블 확인
        if (!tryMarkProcessed(eventId)) {
            return;
        }

        // 티켓 중복 체크: 이미 해당 티켓 ID로 예약이 있는지 확인
        Optional<Reservation> existing = reservationRepository.findByTicketId(event.ticketId());
        if (existing.isPresent()) {
            log.warn("ticket issued already exists. eventId={}, ticketId={}", eventId, event.ticketId());
            return;
        }

        // 예약 객체 생성 및 저장
        Reservation reservation = Reservation.create(
                generateReservationNo(eventId),
                event.ticketId(),
                event.performanceId(),
                event.performanceOptionId(),
                event.performanceTitle(),
                event.performanceImg(),
                event.venueName(),
                event.ownerUserId(),
                startAt,
                endAt,
                event.seatId(),
                event.seatLabel(),
                event.seatType(),
                event.seatNumber(),
                event.price()
        );

        saveWithRetry(eventId, reservation);
    }

    private boolean tryMarkProcessed(String eventId) {
        try {
            processedEventRepository.saveAndFlush(ProcessedEvent.create(eventId));
            return true;
        } catch (DataIntegrityViolationException | EntityExistsException ex) {
            log.info("ticket issued already processed. eventId={}", eventId);
            return false;
        }
    }

    // 이벤트 메시지의 필수 데이터 누락 여부 및 티켓 상태를 검증
    private boolean hasMissingRequiredFields(TicketIssuedEvent event) {
        if (isBlank(event.occurredAt()) || isBlank(event.status())) {
            return true;
        }
        if (event.ticketId() == null || event.ownerUserId() == null
                || event.performanceId() == null || event.performanceOptionId() == null
                || event.seatId() == null || event.seatNumber() == null
                || event.price() == null) {
            return true;
        }
        if (isBlank(event.seatLabel()) || isBlank(event.seatType())
                || isBlank(event.performanceTitle()) || isBlank(event.performanceImg())
                || isBlank(event.venueName())
                || isBlank(event.performanceStartAt()) || isBlank(event.performanceEndAt())) {
            return true;
        }
        if (!STATUS_ISSUED.equals(event.status())) {
            return true;
        }
        return false;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private LocalDateTime parseKstOrNull(String value, String fieldName, String eventId) {
        try {
            if (value == null || value.isBlank()) {
                return null;
            }
            if (OFFSET_PATTERN.matcher(value).matches()) {
                return OffsetDateTime.parse(value)
                        .atZoneSameInstant(KST)
                        .toLocalDateTime();
            }
            return LocalDateTime.parse(value);
        } catch (Exception ex) {
            log.warn("ticket issued invalid time field. eventId={}, field={}, value={}", eventId, fieldName, value);
            return null;
        }
    }

    // 예약 시스템에서 사용할 고유 예약 번호를 생성
    private String generateReservationNo(String eventId) {
        String reservationNo = ReservationNoGenerator.generate();
        if (reservationNo == null || reservationNo.isBlank()) {
            log.warn("reservationNo generation failed. eventId={}", eventId);
        }
        return reservationNo;
    }

    // 예약을 DB에 저장하며, 예약 번호 중복 시 재시도 로직을 수행
    private void saveWithRetry(String eventId, Reservation reservation) {
        for (int attempt = 0; attempt < RESERVATION_NO_RETRY_MAX; attempt++) {
            try {
                reservationRepository.save(reservation);
                log.info("ticket issued reservation created. eventId={}, ticketId={}, reservationNo={}",
                        eventId, reservation.getTicketId(), reservation.getReservationNo());
                return;
            } catch (DataIntegrityViolationException ex) {
                if (reservationRepository.findByTicketId(reservation.getTicketId()).isPresent()) {
                    log.warn("ticket issued duplicate ticketId. eventId={}, ticketId={}",
                            eventId, reservation.getTicketId());
                    return;
                }

                if (attempt == RESERVATION_NO_RETRY_MAX - 1) {
                    throw ex;
                }

                String newReservationNo = ReservationNoGenerator.generate();
                reservation.swapReservationNo(newReservationNo);
                log.warn("ticket issued reservationNo collision. retry={}, eventId={}, newReservationNo={}",
                        attempt + 1, eventId, newReservationNo);
            }
        }
    }
}
