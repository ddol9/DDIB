package com.a406.ddib.ticketing.domain.performance.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.a406.ddib.ticketing.domain.performance.exception.PerformanceErrorCode;
import com.a406.ddib.ticketing.domain.performance.model.dto.PerformanceRequest;
import com.a406.ddib.ticketing.domain.performance.model.dto.PerformanceResponse;
import com.a406.ddib.ticketing.domain.performance.model.dto.SeatResponse;
import com.a406.ddib.ticketing.domain.performance.model.entity.Performance;
import com.a406.ddib.ticketing.domain.performance.model.entity.Seat;
import com.a406.ddib.ticketing.domain.performance.model.entity.SeatTypePrice;
import com.a406.ddib.ticketing.domain.performance.model.entity.Venue;
import com.a406.ddib.ticketing.domain.performance.model.repository.PerformanceRepository;
import com.a406.ddib.ticketing.domain.performance.model.repository.SeatRepository;
import com.a406.ddib.ticketing.domain.performance.model.repository.SeatTypePriceRepository;
import com.a406.ddib.ticketing.domain.performance.model.repository.VenueRepository;
import com.a406.ddib.ticketing.global.exception.CustomException;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PerformanceService {

    private final PerformanceRepository performanceRepository;
    private final VenueRepository venueRepository;
    private final SeatRepository seatRepository;
    private final SeatTypePriceRepository seatTypePriceRepository;

    @Transactional
    public PerformanceResponse createPerformance(PerformanceRequest request) {
        Venue venue = venueRepository.findById(request.getVenueId())
                .orElseThrow(() -> new CustomException(PerformanceErrorCode.VENUE_NOT_FOUND));

        Performance performance = Performance.create(
                venue,
                request.getCategory(),
                request.getTitle(),
                request.getDescription(),
                request.getStartDate(),
                request.getEndDate(),
                request.getMaxTicketsPerUser(),
                request.getPerformanceImg(),
                request.getBookingStartAt(),
                request.getBookingEndAt()
        );

        Performance savedPerformance = performanceRepository.save(performance);

        return PerformanceResponse.from(savedPerformance);
    }

    public PerformanceResponse getPerformance(Long performanceId) {
        Performance performance = performanceRepository.findById(performanceId)
                .orElseThrow(() -> new CustomException(PerformanceErrorCode.PERFORMANCE_NOT_FOUND));

        return PerformanceResponse.from(performance);
    }

    public List<PerformanceResponse> getAllPerformances() {
        return performanceRepository.findAll().stream()
                .map(PerformanceResponse::from)
                .collect(Collectors.toList());
    }

    public List<SeatResponse> getSeatInfo(Long performanceId) {
        Performance performance = performanceRepository.findById(performanceId)
                .orElseThrow(() -> new CustomException(PerformanceErrorCode.PERFORMANCE_NOT_FOUND));

        Venue venue = performance.getVenue();

        List<SeatTypePrice> prices = seatTypePriceRepository.findAllByPerformanceId(performanceId);
        List<Seat> seats = seatRepository.findAllByVenueId(venue.getId());

        // Row 기준으로 그룹 그룹핑
        // A,B -> VVIP; C,D,E -> VIP; F,G,H -> R; Others -> S
        java.util.Map<String, List<String>> rowsByType = new java.util.HashMap<>();
        java.util.Map<String, Integer> priceMap = new java.util.HashMap<>();

        for (SeatTypePrice price : prices) {
            String label = price.getSeatLabel();
            String type = price.getSeatType();
            priceMap.put(type, price.getPrice());
            
            rowsByType.computeIfAbsent(type, k -> new java.util.ArrayList<>()).add(label);
        }

        return rowsByType.entrySet().stream()
                .map(entry -> {
                    String type = entry.getKey();
                    List<String> rows = entry.getValue();
                    int price = priceMap.get(type);

                    // Count seats for these rows
                    // Assuming rows list contains seatLabels like "A", "B"
                    int count = (int) seats.stream()
                            .filter(s -> rows.contains(s.getSeatLabel()))
                            .count();
                            
                    // Normalize count per row? SeatResponse expects seatsPerRow. 
                    // If multiple rows (labels) are grouped into one type, maybe avg or sum?
                    // Previous logic: calculated for sampleRow. 
                    // user says: seat_label is category (A, B...).
                    // If we have multiple labels in this type?
                    // Let's assume equal distribution for now or just total count / num rows
                    int seatsPerRow = rows.isEmpty() ? 0 : count / rows.size();

                    return SeatResponse.builder()
                            .seatType(type)
                            .rows(rows)
                            .seatsPerRow(seatsPerRow)
                            .price(price)
                            .build();
                })
                .collect(Collectors.toList());
    }


}
