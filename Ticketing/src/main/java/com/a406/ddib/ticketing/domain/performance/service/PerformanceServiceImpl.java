package com.a406.ddib.ticketing.domain.performance.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.a406.ddib.ticketing.domain.performance.exception.PerformanceErrorCode;
import com.a406.ddib.ticketing.domain.performance.model.dto.PerformanceRequest;
import com.a406.ddib.ticketing.domain.performance.model.dto.PerformanceResponse;
import com.a406.ddib.ticketing.domain.performance.model.entity.Performance;
import com.a406.ddib.ticketing.domain.performance.model.repository.PerformanceRepository;
import com.a406.ddib.ticketing.domain.performance.model.dto.SeatResponse;
import com.a406.ddib.ticketing.domain.performance.model.entity.Seat;
import com.a406.ddib.ticketing.domain.performance.model.entity.SeatTypePrice;
import com.a406.ddib.ticketing.domain.performance.model.repository.SeatRepository;
import com.a406.ddib.ticketing.domain.performance.model.repository.SeatTypePriceRepository;
import com.a406.ddib.ticketing.domain.performance.model.entity.Venue;
import com.a406.ddib.ticketing.domain.performance.model.repository.VenueRepository;
import com.a406.ddib.ticketing.global.exception.CustomException;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PerformanceServiceImpl implements PerformanceService {

    private final PerformanceRepository performanceRepository;
    private final VenueRepository venueRepository;
    private final SeatRepository seatRepository;
    private final SeatTypePriceRepository seatTypePriceRepository;

    @Override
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
                request.getBookingStartDate(),
                request.getBookingEndDate()
        );

        Performance savedPerformance = performanceRepository.save(performance);

        return PerformanceResponse.from(savedPerformance);
    }

    @Override
    public PerformanceResponse getPerformance(Long performanceId) {
        Performance performance = performanceRepository.findById(performanceId)
                .orElseThrow(() -> new CustomException(PerformanceErrorCode.PERFORMANCE_NOT_FOUND));

        return PerformanceResponse.from(performance);
    }

    @Override
    public List<PerformanceResponse> getAllPerformances() {
        return performanceRepository.findAll().stream()
                .map(PerformanceResponse::from)
                .collect(Collectors.toList());
    }
    @Override
    public List<SeatResponse> getSeatInfo(Long performanceId) {
        Performance performance = performanceRepository.findById(performanceId)
                .orElseThrow(() -> new CustomException(PerformanceErrorCode.PERFORMANCE_NOT_FOUND));

        Venue venue = performance.getVenue();

        List<SeatTypePrice> prices = seatTypePriceRepository.findAllByPerformanceId(performanceId);

        List<Seat> seats = seatRepository.findAllByVenueId(venue.getId());

        // Row 기준으로 그룹 그룹핑
        // A,B -> VVIP; C,D,E -> VIP; F,G,H -> R; Others -> S
        java.util.Map<String, List<String>> rowsByType = new java.util.HashMap<>();

        java.util.Map<String, Integer> priceMap = prices.stream()
                .collect(Collectors.toMap(SeatTypePrice::getSeatType, SeatTypePrice::getPrice));

        seats.stream().map(s -> s.getSeatLabel().split("-")[0])
                .distinct()
                .sorted()
                .forEach(row -> {
                    String type = mapRowToType(row);
                    if (priceMap.containsKey(type)) {
                        rowsByType.computeIfAbsent(type, k -> new java.util.ArrayList<>()).add(row);
                    }
                });

        return rowsByType.entrySet().stream()
                .map(entry -> {
                    String type = entry.getKey();
                    List<String> rows = entry.getValue();
                    int price = priceMap.get(type);
                    // Calculate seats per row (assuming symmetric)
                    // Take the first row and count seats
                    String sampleRow = rows.get(0);
                    int count = (int) seats.stream().filter(s -> s.getSeatLabel().startsWith(sampleRow + "-")).count();
                    
                    return SeatResponse.builder()
                            .seatType(type)
                            .rows(rows)
                            .seatsPerRow(count)
                            .price(price)
                            .build();
                })
                .collect(Collectors.toList());
    }

    private String mapRowToType(String row) {
        if (row.equals("A") || row.equals("B")) return "VVIP";
        if (row.equals("C") || row.equals("D") || row.equals("E")) return "VIP";
        if (row.equals("F") || row.equals("G") || row.equals("H")) return "R";
        return "S"; // Fallback
    }
}
