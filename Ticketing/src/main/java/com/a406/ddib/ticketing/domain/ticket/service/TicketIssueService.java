package com.a406.ddib.ticketing.domain.ticket.service;

import com.a406.ddib.ticketing.domain.performance.model.entity.Performance;
import com.a406.ddib.ticketing.domain.performance.model.entity.PerformanceOption;
import com.a406.ddib.ticketing.domain.performance.model.entity.SeatTypePrice;
import com.a406.ddib.ticketing.domain.performance.model.repository.PerformanceOptionRepository;
import com.a406.ddib.ticketing.domain.performance.model.repository.PerformanceRepository;
import com.a406.ddib.ticketing.domain.performance.model.repository.SeatTypePriceRepository;
import com.a406.ddib.ticketing.domain.seat.model.entity.Seat;
import com.a406.ddib.ticketing.domain.seat.model.repository.SeatRepository;
import com.a406.ddib.ticketing.domain.payment.dto.PaymentSuccessEvent;
import com.a406.ddib.ticketing.domain.ticket.outbox.TicketOutboxEventPublisher;
import com.a406.ddib.ticketing.domain.ticket.model.entity.Ticket;
import com.a406.ddib.ticketing.domain.ticket.model.entity.TicketStatus;
import com.a406.ddib.ticketing.domain.ticket.model.repository.TicketRepository;
import com.a406.ddib.ticketing.global.model.constant.QueueKeyManager;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class TicketIssueService {

	private static final EnumSet<TicketStatus> ACTIVE_STATUSES = EnumSet.of(
		TicketStatus.ISSUED,
		TicketStatus.USED,
		TicketStatus.EXPIRED
	);

	private final TicketRepository ticketRepository;
	private final SeatRepository seatRepository;
	private final PerformanceRepository performanceRepository;
	private final PerformanceOptionRepository performanceOptionRepository;
	private final SeatTypePriceRepository seatTypePriceRepository;
	private final RedisTemplate<String, String> redisTemplate;
	private final QueueKeyManager queueKeyManager;
	private final TicketOutboxEventPublisher ticketOutboxEventPublisher;

	@Transactional
	public int issueTickets(PaymentSuccessEvent event) {
		List<Ticket> tickets = new ArrayList<>();
		Long performanceId = event.getPerformanceId();
		Long optionId = event.getOptionId();
		Performance performance = performanceRepository.findById(performanceId)
			.orElseThrow(() -> new IllegalArgumentException("Performance not found: " + performanceId));
		PerformanceOption option = performanceOptionRepository.findById(optionId)
			.orElseThrow(() -> new IllegalArgumentException("PerformanceOption not found: " + optionId));

		for (String seatIdValue : event.getSeatIds()) {
			Long seatId = parseSeatId(seatIdValue);
			if (ticketRepository.existsByPerformanceIdAndSeatIdAndStatusIn(
				performanceId,
				seatId,
				ACTIVE_STATUSES
			)) {
				log.info("Ticket already issued: performanceId={}, seatId={}", performanceId, seatId);
				continue;
			}

			Seat seat = seatRepository.findById(seatId)
				.orElseThrow(() -> new IllegalArgumentException("Seat not found: " + seatId));
			SeatTypePrice seatTypePrice = seatTypePriceRepository
				.findByPerformanceIdAndSeatLabel(performanceId, seat.getSeatLabel())
				.orElseThrow(() -> new IllegalArgumentException("SeatTypePrice not found: " + seat.getSeatLabel()));

			Ticket ticket = Ticket.create(
				event.getUserId(),
				event.getPaymentId(),
				TicketStatus.ISSUED,
				seatTypePrice.getPrice(),
				performanceId,
				optionId,
				seatId,
				seatTypePrice.getSeatType()
			);
			tickets.add(ticket);
			updateSeatRedis(performanceId, optionId, seatId);
		}

		ticketRepository.saveAll(tickets);
		for (Ticket ticket : tickets) {
			Seat seat = seatRepository.findById(ticket.getSeatId())
				.orElseThrow(() -> new IllegalArgumentException("Seat not found: " + ticket.getSeatId()));
			SeatTypePrice seatTypePrice = seatTypePriceRepository
				.findByPerformanceIdAndSeatLabel(performanceId, seat.getSeatLabel())
				.orElseThrow(() -> new IllegalArgumentException("SeatTypePrice not found: " + seat.getSeatLabel()));
			ticketOutboxEventPublisher.publishIssued(ticket, seat, seatTypePrice, performance, option);
		}
		return tickets.size();
	}

	private Long parseSeatId(String seatId) {
		if (seatId == null || seatId.isBlank()) {
			throw new IllegalArgumentException("seatId is blank");
		}
		try {
			return Long.parseLong(seatId);
		} catch (NumberFormatException ex) {
			throw new IllegalArgumentException("seatId is not numeric: " + seatId, ex);
		}
	}

	private void updateSeatRedis(Long performanceId, Long optionId, Long seatId) {
		if (performanceId == null || optionId == null || seatId == null) {
			return;
		}
		String soldKey = queueKeyManager.getSoldSeatsKey(performanceId, optionId);
		String occupiedKey = queueKeyManager.getOccupiedSeatsKey(performanceId, optionId);
		String lockKey = queueKeyManager.getSeatLockKey(performanceId, optionId, seatId);

		String seatValue = String.valueOf(seatId);
		redisTemplate.opsForSet().add(soldKey, seatValue);
		redisTemplate.opsForSet().remove(occupiedKey, seatValue);
		redisTemplate.delete(lockKey);
	}
}
