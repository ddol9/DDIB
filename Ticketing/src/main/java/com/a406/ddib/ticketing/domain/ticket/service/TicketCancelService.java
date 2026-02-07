package com.a406.ddib.ticketing.domain.ticket.service;

import com.a406.ddib.ticketing.domain.payment.dto.PaymentCanceledEvent;
import com.a406.ddib.ticketing.domain.payment.dto.SeatBroadcastMessage;
import com.a406.ddib.ticketing.domain.ticket.event.TicketRefundedReservationEvent;
import com.a406.ddib.ticketing.domain.ticket.event.TicketRefundedSwapEvent;
import com.a406.ddib.ticketing.domain.ticket.model.entity.Ticket;
import com.a406.ddib.ticketing.domain.ticket.model.entity.TicketStatus;
import com.a406.ddib.ticketing.domain.ticket.model.repository.TicketRepository;
import com.a406.ddib.ticketing.domain.ticket.event.TicketEventType;
import com.a406.ddib.ticketing.domain.ticket.outbox.TicketOutboxEventPublisher;
import com.a406.ddib.ticketing.global.model.constant.QueueKeyManager;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class TicketCancelService {

	private static final String SEAT_BROADCAST_CHANNEL = "seat:broadcast";
	private static final String SEAT_RELEASED = "SEAT_RELEASED";
	private static final ZoneId KST = ZoneId.of("Asia/Seoul");
	private static final DateTimeFormatter ISO_OFFSET_FORMATTER = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

	private final TicketRepository ticketRepository;
	private final RedisTemplate<String, String> redisTemplate;
	private final StringRedisTemplate redisBusTemplate;
	private final QueueKeyManager queueKeyManager;
	private final ObjectMapper objectMapper;
	private final TicketOutboxEventPublisher ticketOutboxEventPublisher;
	private final Clock clock;

	public TicketCancelService(TicketRepository ticketRepository,
							   RedisTemplate<String, String> redisTemplate,
							   @Qualifier("redisBusTemplate") StringRedisTemplate redisBusTemplate,
							   QueueKeyManager queueKeyManager,
							   ObjectMapper objectMapper,
							   TicketOutboxEventPublisher ticketOutboxEventPublisher,
							   Clock clock) {
		this.ticketRepository = ticketRepository;
		this.redisTemplate = redisTemplate;
		this.redisBusTemplate = redisBusTemplate;
		this.queueKeyManager = queueKeyManager;
		this.objectMapper = objectMapper;
		this.ticketOutboxEventPublisher = ticketOutboxEventPublisher;
		this.clock = clock;
	}

	@Transactional
	public void cancelTickets(PaymentCanceledEvent event) {
		if (event == null) {
			return;
		}

		List<Ticket> tickets = event.getPaymentId() != null
			? ticketRepository.findAllByPaymentId(event.getPaymentId())
			: List.of();
		List<Ticket> canceledTickets = new ArrayList<>();
		List<Long> releasedSeatIds = new ArrayList<>();

		for (Ticket ticket : tickets) {
			if (ticket.getStatus() == TicketStatus.CANCELLED) {
				continue;
			}
			if (ticket.getStatus() != TicketStatus.ISSUED) {
				log.info("취소 불가 상태입니다. ticketId={}, status={}", ticket.getId(), ticket.getStatus());
				continue;
			}
			ticket.cancel();
			canceledTickets.add(ticket);
			releasedSeatIds.add(ticket.getSeatId());
		}

		releaseSeatRedis(event, tickets, releasedSeatIds);
		publishRefundedEvents(event, canceledTickets);

		if (tickets.isEmpty()) {
			log.warn("paymentId로 티켓을 찾을 수 없습니다. paymentId={}", event.getPaymentId());
		} else if (canceledTickets.isEmpty()) {
			log.warn("취소 대상 티켓이 없습니다. paymentId={}", event.getPaymentId());
		}
	}

	private void releaseSeatRedis(PaymentCanceledEvent event, List<Ticket> tickets, List<Long> releasedSeatIds) {
		List<String> seatIds = resolveSeatIds(event, releasedSeatIds, tickets.isEmpty());
		if (seatIds.isEmpty()) {
			return;
		}

		Long performanceId = event.getPerformanceId();
		Long optionId = event.getOptionId();
		if (performanceId != null && optionId != null) {
			releaseSeatRedis(performanceId, optionId, seatIds);
			publishSeatReleasedEvent(performanceId, optionId, seatIds);
			return;
		}

		if (tickets.isEmpty()) {
			log.warn("공연/회차 정보가 없어 좌석 복원을 스킵합니다. paymentId={}", event.getPaymentId());
			return;
		}

		Map<SeatGroupKey, List<String>> grouped = new LinkedHashMap<>();
		Set<Long> targetSeatIds = new HashSet<>(releasedSeatIds);
		for (Ticket ticket : tickets) {
			if (!targetSeatIds.contains(ticket.getSeatId())) {
				continue;
			}
			SeatGroupKey key = new SeatGroupKey(ticket.getPerformanceId(), ticket.getPerformanceOptionId());
			grouped.computeIfAbsent(key, ignored -> new ArrayList<>())
				.add(String.valueOf(ticket.getSeatId()));
		}

		for (Map.Entry<SeatGroupKey, List<String>> entry : grouped.entrySet()) {
			SeatGroupKey key = entry.getKey();
			List<String> seats = entry.getValue();
			releaseSeatRedis(key.performanceId, key.optionId, seats);
			publishSeatReleasedEvent(key.performanceId, key.optionId, seats);
		}
	}

	private List<String> resolveSeatIds(PaymentCanceledEvent event, List<Long> releasedSeatIds, boolean allowFallback) {
		if (!releasedSeatIds.isEmpty()) {
			List<String> seatIds = new ArrayList<>();
			for (Long seatId : releasedSeatIds) {
				if (seatId != null) {
					seatIds.add(String.valueOf(seatId));
				}
			}
			return seatIds;
		}
		if (allowFallback && event.getSeatIds() != null && !event.getSeatIds().isEmpty()) {
			return event.getSeatIds();
		}
		List<String> seatIds = new ArrayList<>();
		return seatIds;
	}

	private void releaseSeatRedis(Long performanceId, Long optionId, List<String> seatIds) {
		if (performanceId == null || optionId == null) {
			return;
		}
		String soldKey = queueKeyManager.getSoldSeatsKey(performanceId, optionId);
		String occupiedKey = queueKeyManager.getOccupiedSeatsKey(performanceId, optionId);

		for (String seatId : seatIds) {
			if (seatId == null || seatId.isBlank()) {
				continue;
			}
			redisTemplate.opsForSet().remove(soldKey, seatId);
			redisTemplate.opsForSet().remove(occupiedKey, seatId);
			deleteSeatLock(performanceId, optionId, seatId);
		}
	}

	private void deleteSeatLock(Long performanceId, Long optionId, String seatId) {
		try {
			long parsed = Long.parseLong(seatId);
			String lockKey = queueKeyManager.getSeatLockKey(performanceId, optionId, parsed);
			redisTemplate.delete(lockKey);
		} catch (NumberFormatException ex) {
			log.warn("seatId 형식이 올바르지 않습니다. seatId={}", seatId);
		}
	}

	private void publishSeatReleasedEvent(Long performanceId, Long optionId, List<String> seatIds) {
        List<Long> parsedSeatIds = seatIds.stream()
            .map(Long::parseLong)
            .toList();
        SeatBroadcastMessage event = SeatBroadcastMessage.builder()
            .type(SEAT_RELEASED)
            .performanceId(performanceId)
            .optionId(optionId)
            .userId(null)
            .seatIds(parsedSeatIds)
            .timestamp(LocalDateTime.now().format(DateTimeFormatter.ISO_DATE_TIME))
            .build();

		try {
			String message = objectMapper.writeValueAsString(event);
			redisBusTemplate.convertAndSend(SEAT_BROADCAST_CHANNEL, message);
			log.info(
				"SEAT_RELEASED 이벤트 발행: performanceId={}, optionId={}, seats={}",
				performanceId,
				optionId,
				seatIds.size()
			);
        } catch (JsonProcessingException ex) {
            log.error("SeatBroadcastMessage 직렬화 실패", ex);
        }
	}

	private void publishRefundedEvents(PaymentCanceledEvent event, List<Ticket> canceledTickets) {
		if (canceledTickets.isEmpty()) {
			return;
		}
		String traceId = event.getTraceId();
		String occurredAt = nowKst();

		for (Ticket ticket : canceledTickets) {
			String eventId = UUID.randomUUID().toString();

			TicketRefundedReservationEvent reservationEvent = new TicketRefundedReservationEvent(
				eventId,
				TicketEventType.REFUNDED.code(),
				occurredAt,
				traceId,
				ticket.getId()
			);
			ticketOutboxEventPublisher.publishRefundedToReservation(
				String.valueOf(ticket.getId()),
				reservationEvent
			);

			TicketRefundedSwapEvent swapEvent = new TicketRefundedSwapEvent(
				eventId,
				TicketEventType.REFUNDED.code(),
				occurredAt,
				traceId,
				ticket.getId(),
				ticket.getOwnerUserId()
			);
			ticketOutboxEventPublisher.publishRefundedToSwap(
				String.valueOf(ticket.getId()),
				swapEvent
			);
		}
	}

	private String nowKst() {
		return ZonedDateTime.now(clock.withZone(KST)).format(ISO_OFFSET_FORMATTER);
	}

	private record SeatGroupKey(Long performanceId, Long optionId) {
	}
}
