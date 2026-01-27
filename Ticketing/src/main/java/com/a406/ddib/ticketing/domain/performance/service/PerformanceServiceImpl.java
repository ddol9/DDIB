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
import com.a406.ddib.ticketing.domain.venue.exception.VenueErrorCode;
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

    @Override
    @Transactional
    public PerformanceResponse createPerformance(PerformanceRequest request) {
        Venue venue = venueRepository.findById(request.getVenueId())
                .orElseThrow(() -> new CustomException(VenueErrorCode.VENUE_NOT_FOUND));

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
}
