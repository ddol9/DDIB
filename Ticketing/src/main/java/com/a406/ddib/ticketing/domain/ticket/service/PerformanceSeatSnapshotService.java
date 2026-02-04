package com.a406.ddib.ticketing.domain.ticket.service;

import com.a406.ddib.ticketing.domain.performance.model.entity.Performance;
import com.a406.ddib.ticketing.domain.performance.model.entity.PerformanceOption;
import com.a406.ddib.ticketing.domain.performance.model.entity.SeatTypePrice;
import com.a406.ddib.ticketing.domain.performance.model.repository.PerformanceOptionRepository;
import com.a406.ddib.ticketing.domain.performance.model.repository.SeatTypePriceRepository;
import com.a406.ddib.ticketing.domain.seat.model.entity.Seat;
import com.a406.ddib.ticketing.domain.seat.model.repository.SeatRepository;
import com.a406.ddib.ticketing.domain.ticket.model.dto.PerformanceSeatSnapshotItem;
import com.a406.ddib.ticketing.domain.ticket.model.dto.PerformanceSeatSnapshotResponse;
import com.a406.ddib.ticketing.domain.ticket.model.entity.Ticket;
import com.a406.ddib.ticketing.domain.ticket.model.entity.TicketStatus;
import com.a406.ddib.ticketing.domain.ticket.model.repository.TicketRepository;
import com.a406.ddib.ticketing.global.exception.CommonErrorCode;
import com.a406.ddib.ticketing.global.exception.CustomException;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PerformanceSeatSnapshotService {

    private final PerformanceOptionRepository performanceOptionRepository;
    private final SeatRepository seatRepository;
    private final SeatTypePriceRepository seatTypePriceRepository;
    private final TicketRepository ticketRepository;

    public PerformanceSeatSnapshotResponse getSeatSnapshot(Long performanceOptionId) {
        // 회차 정보 조회 및 관련 ID(공연 ID, 공연장 ID) 추출
        PerformanceOption option = performanceOptionRepository.findById(performanceOptionId)
                .orElseThrow(() -> new CustomException(CommonErrorCode.INVALID_REQUEST));

        Performance performance = option.getPerformance();
        Long performanceId = performance.getId();
        Long venueId = performance.getVenue().getId();

        // 공연장의 전체 좌석 정보 조회
        List<Seat> seats = seatRepository.findAllByVenueId(venueId);
        if (seats.isEmpty()) {
            throw new CustomException(CommonErrorCode.INTERNAL_SERVER_ERROR);
        }

        // 공연별 좌석 등급 및 가격 정보를 Map에 담아 빠른 조회가 가능하도록
        Map<String, SeatTypePrice> seatTypePriceMap = new HashMap<>();
        for (SeatTypePrice seatTypePrice : seatTypePriceRepository.findAllByPerformanceId(performanceId)) {
            seatTypePriceMap.put(seatTypePrice.getSeatLabel(), seatTypePrice);
        }

        // 해당 회차에서 이미 발권(ISSUED)된 티켓 목록 조회 (예매 상태 확인용)
        Map<Long, Long> issuedTicketMap = new HashMap<>();
        for (Ticket ticket : ticketRepository.findAllByPerformanceOptionIdAndStatus(performanceOptionId, TicketStatus.ISSUED)) {
            issuedTicketMap.put(ticket.getSeatId(), ticket.getId());
        }

        // 전체 좌석 목록을 순회하며 예매 현황 아이템 생성
        List<PerformanceSeatSnapshotItem> items = seats.stream()
                // eatLabel 순, 그 안에서 seatNumber 순으로 정렬 (프론트 렌더링 편의)
                .sorted(Comparator.comparing(Seat::getSeatLabel).thenComparing(Seat::getSeatNumber))
                .map(seat -> {
                    SeatTypePrice seatTypePrice = seatTypePriceMap.get(seat.getSeatLabel());
                    if (seatTypePrice == null) {
                        throw new CustomException(CommonErrorCode.INTERNAL_SERVER_ERROR);
                    }

                    // 해당 좌석에 발권된 티켓 ID가 있는지 확인
                    Long ticketId = issuedTicketMap.get(seat.getId());
                    boolean hasTicket = ticketId != null;
                    return PerformanceSeatSnapshotItem.of(
                            seat.getId(),
                            seat.getSeatLabel(),
                            seat.getSeatNumber(),
                            seatTypePrice.getSeatType(),
                            seatTypePrice.getPrice(),
                            hasTicket,
                            ticketId
                    );
                })
                .toList();

        return PerformanceSeatSnapshotResponse.of(performanceId, performanceOptionId, items);
    }
}
