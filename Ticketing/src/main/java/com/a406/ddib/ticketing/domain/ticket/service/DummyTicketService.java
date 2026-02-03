package com.a406.ddib.ticketing.domain.ticket.service;

import com.a406.ddib.ticketing.domain.performance.model.entity.Performance;
import com.a406.ddib.ticketing.domain.performance.model.entity.PerformanceOption;
import com.a406.ddib.ticketing.domain.performance.model.entity.SeatTypePrice;
import com.a406.ddib.ticketing.domain.performance.model.repository.PerformanceOptionRepository;
import com.a406.ddib.ticketing.domain.performance.model.repository.PerformanceRepository;
import com.a406.ddib.ticketing.domain.performance.model.repository.SeatTypePriceRepository;
import com.a406.ddib.ticketing.domain.seat.model.entity.Seat;
import com.a406.ddib.ticketing.domain.seat.model.repository.SeatRepository;
import com.a406.ddib.ticketing.domain.ticket.model.dto.DummyTicketRequest;
import com.a406.ddib.ticketing.domain.ticket.model.dto.DummyTicketResponse;
import com.a406.ddib.ticketing.domain.ticket.model.entity.Ticket;
import com.a406.ddib.ticketing.domain.ticket.model.entity.TicketStatus;
import com.a406.ddib.ticketing.domain.ticket.model.repository.TicketRepository;
import com.a406.ddib.ticketing.global.model.constant.QueueKeyManager;
import com.a406.ddib.ticketing.global.exception.CommonErrorCode;
import com.a406.ddib.ticketing.global.exception.CustomException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DummyTicketService {

	private static final Long DEFAULT_USER_ID = 1L;
	private static final int DEFAULT_COUNT = 1;
	private static final EnumSet<TicketStatus> ACTIVE_STATUSES = EnumSet.of(
		TicketStatus.ISSUED,
		TicketStatus.USED,
		TicketStatus.EXPIRED
	);

	private final PerformanceRepository performanceRepository;
	private final PerformanceOptionRepository performanceOptionRepository;
	private final SeatRepository seatRepository;
	private final SeatTypePriceRepository seatTypePriceRepository;
	private final TicketRepository ticketRepository;
	private final RedisTemplate<String, String> redisTemplate;
	private final QueueKeyManager queueKeyManager;

	@Transactional
	public DummyTicketResponse createDummyTickets(DummyTicketRequest request) {
		Long userId = request != null && request.userId() != null ? request.userId() : DEFAULT_USER_ID;
		int count = request != null && request.count() != null ? request.count() : DEFAULT_COUNT;
		if (count <= 0) {
			count = DEFAULT_COUNT;
		}

		Performance performance = resolvePerformance(request);
		PerformanceOption option = resolveOption(performance, request);
		List<Seat> seats = seatRepository.findAllByVenueId(performance.getVenue().getId());
		if (seats.isEmpty()) {
			throw new IllegalStateException("Seat not found for venueId=" + performance.getVenue().getId());
		}

		List<Long> ticketIds = new ArrayList<>();
		List<Long> seatIds = new ArrayList<>();

		seats.sort(Comparator.comparing(Seat::getId));
		for (Seat seat : seats) {
			if (ticketIds.size() >= count) {
				break;
			}
			if (ticketRepository.existsByPerformanceIdAndSeatIdAndStatusIn(
				performance.getId(),
				seat.getId(),
				ACTIVE_STATUSES
			)) {
				continue;
			}
			Optional<SeatTypePrice> seatTypePrice = seatTypePriceRepository
				.findByPerformanceIdAndSeatLabel(performance.getId(), seat.getSeatLabel());
			if (seatTypePrice.isEmpty()) {
				continue;
			}

			Ticket ticket = Ticket.create(
				userId,
				generatePaymentId(),
				TicketStatus.ISSUED,
				seatTypePrice.get().getPrice(),
				performance.getId(),
				option.getId(),
				seat.getId(),
				seatTypePrice.get().getSeatType()
			);
			Ticket saved = ticketRepository.save(ticket);
			ticketIds.add(saved.getId());
			seatIds.add(seat.getId());
			updateSeatRedis(performance.getId(), option.getId(), seat.getId());
		}

		return new DummyTicketResponse(userId, performance.getId(), option.getId(), ticketIds, seatIds);
	}

	private Performance resolvePerformance(DummyTicketRequest request) {
		Long performanceId = normalizeId(request != null ? request.performanceId() : null);
		if (performanceId != null) {
			return performanceRepository.findById(performanceId)
				.orElseThrow(() -> new CustomException(CommonErrorCode.INVALID_REQUEST));
		}
		return performanceRepository.findAll()
			.stream()
			.min(Comparator.comparing(Performance::getId))
			.orElseThrow(() -> new CustomException(CommonErrorCode.INVALID_REQUEST));
	}

	private PerformanceOption resolveOption(Performance performance, DummyTicketRequest request) {
		Long optionId = normalizeId(request != null ? request.optionId() : null);
		if (optionId != null) {
			return performanceOptionRepository.findById(optionId)
				.orElseThrow(() -> new CustomException(CommonErrorCode.INVALID_REQUEST));
		}
		return performanceOptionRepository.findAllByPerformanceIdOrderByStartAtAsc(performance.getId())
			.stream()
			.findFirst()
			.orElseThrow(() -> new CustomException(CommonErrorCode.INVALID_REQUEST));
	}

	private Long generatePaymentId() {
		return System.currentTimeMillis();
	}

	private Long normalizeId(Long id) {
		if (id == null || id <= 0) {
			return null;
		}
		return id;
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
