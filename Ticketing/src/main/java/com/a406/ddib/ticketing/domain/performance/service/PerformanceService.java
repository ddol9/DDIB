package com.a406.ddib.ticketing.domain.performance.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import com.a406.ddib.ticketing.domain.seat.model.entity.Seat;
import com.a406.ddib.ticketing.domain.seat.model.repository.SeatRepository;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.a406.ddib.ticketing.domain.performance.exception.PerformanceErrorCode;
import com.a406.ddib.ticketing.domain.performance.model.dto.PerformanceOptionResponse;
import com.a406.ddib.ticketing.domain.performance.model.dto.PerformanceRequest;
import com.a406.ddib.ticketing.domain.performance.model.dto.PerformanceResponse;

import com.a406.ddib.ticketing.domain.performance.model.entity.Performance;
import com.a406.ddib.ticketing.domain.performance.model.entity.PerformanceOption;
import com.a406.ddib.ticketing.domain.performance.model.entity.SeatTypePrice;
import com.a406.ddib.ticketing.domain.performance.model.entity.Venue;
import com.a406.ddib.ticketing.domain.performance.model.record.SeatTypeInfo;
import com.a406.ddib.ticketing.domain.performance.model.record.SeatInfo;
import com.a406.ddib.ticketing.domain.performance.model.record.SeatRedisInfo;
import com.a406.ddib.ticketing.domain.performance.model.repository.PerformanceRepository;
import com.a406.ddib.ticketing.domain.performance.model.repository.PerformanceOptionRepository;
import com.a406.ddib.ticketing.domain.performance.model.repository.SeatTypePriceRepository;
import com.a406.ddib.ticketing.domain.performance.model.repository.VenueRepository;
import com.a406.ddib.ticketing.global.exception.CustomException;
import com.a406.ddib.ticketing.global.model.constant.QueueKeyManager;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PerformanceService {

    private final PerformanceRepository performanceRepository;
    private final PerformanceOptionRepository performanceOptionRepository;
    private final VenueRepository venueRepository;
    private final SeatRepository seatRepository;
    private final SeatTypePriceRepository seatTypePriceRepository;
    private final RedisTemplate<String, String> redisTemplate;
    private final ObjectMapper objectMapper;
    private final QueueKeyManager queueKeyManager;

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

        List<PerformanceOption> options = performanceOptionRepository
                .findAllByPerformanceIdOrderByStartAtAsc(performanceId);

        List<PerformanceOptionResponse> optionResponses = options.stream()
                .map(PerformanceOptionResponse::from)
                .toList();

        return PerformanceResponse.from(performance, optionResponses);
    }

    public List<PerformanceResponse> getAllPerformances(com.a406.ddib.ticketing.domain.performance.model.enums.PerformanceCategory category, com.a406.ddib.ticketing.domain.performance.model.enums.PerformanceStatus status) {
        List<Performance> performances;
        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        java.time.LocalDate today = java.time.LocalDate.now();

        if (status == com.a406.ddib.ticketing.domain.performance.model.enums.PerformanceStatus.BOOKING) {
            if (category != null) {
                performances = performanceRepository.findAllByCategoryAndBookingStartAtBeforeAndBookingEndAtAfter(category, now, now);
            } else {
                performances = performanceRepository.findAllByBookingStartAtBeforeAndBookingEndAtAfter(now, now);
            }
        } else if (status == com.a406.ddib.ticketing.domain.performance.model.enums.PerformanceStatus.ENDED) {
            if (category != null) {
                performances = performanceRepository.findAllByCategoryAndEndDateBefore(category, today);
            } else {
                performances = performanceRepository.findAllByEndDateBefore(today);
            }
        } else {
            if (category != null) {
                performances = performanceRepository.findAllByCategory(category);
            } else {
                performances = performanceRepository.findAll();
            }
        }

        return performances.stream()
                .map(PerformanceResponse::from)
                .collect(Collectors.toList());
    }

    public SeatRedisInfo getSeatInfo(Long performanceId, Long optionId) {
        String key = queueKeyManager.getSeatInfoKey(performanceId, optionId);

        // 1. Try Cache
        String cachedValue = redisTemplate.opsForValue().get(key);
        if (cachedValue != null) {
            try {
                SeatRedisInfo redisInfo = objectMapper.readValue(cachedValue, SeatRedisInfo.class);
                return redisInfo;
            } catch (JsonProcessingException e) {
                // Log error and fall back to DB
                log.error("Redis JSON parsing error", e);
            }
        }

        // 2. Cache Miss - Fetch DB
        Performance performance = performanceRepository.findById(performanceId)
                .orElseThrow(() -> new CustomException(PerformanceErrorCode.PERFORMANCE_NOT_FOUND));

        Venue venue = performance.getVenue();

        List<SeatTypePrice> prices = seatTypePriceRepository.findAllByPerformanceId(performanceId);
        List<Seat> seats = seatRepository.findAllByVenueId(venue.getId());

        // 3. Construct Redis Info
        SeatRedisInfo redisInfo = constructRedisInfo(prices, seats);

        // 4. Save to Redis
        try {
            String jsonValue = objectMapper.writeValueAsString(redisInfo);
            // Cache for a reasonable duration, e.g., 30 minutes or until performance end
            redisTemplate.opsForValue().set(key, jsonValue, 30, TimeUnit.MINUTES);
        } catch (JsonProcessingException e) {
            // log.error("Redis caching error", e);
        }

        return redisInfo;
    }

    private SeatRedisInfo constructRedisInfo(List<SeatTypePrice> prices, List<Seat> seats) {
        // 1. Build SeatConfiguration
        Map<String, SeatTypeInfo> configMap = new HashMap<>(); // key: type_price

        for (SeatTypePrice pr : prices) {
            String key = pr.getSeatType() + "_" + pr.getPrice();
            configMap.computeIfAbsent(key, k -> new SeatTypeInfo(pr.getSeatType(), pr.getPrice(), new ArrayList<>(), 0));
            SeatTypeInfo config = configMap.get(key);
            config.rows().add(pr.getSeatLabel());
        }

        List<SeatTypeInfo> finalConfigs = new ArrayList<>();

        for (SeatTypeInfo config : configMap.values()) {
            int maxSeats = 0;
            for (String rowLabel : config.rows()) {
                long count = seats.stream().filter(s -> s.getSeatLabel().equals(rowLabel)).count();
                maxSeats = Math.max(maxSeats, (int) count);
            }
            // Since records are immutable, we create new one with correct seatsPerRow
            finalConfigs.add(new SeatTypeInfo(config.seatType(), config.price(), config.rows(), maxSeats));
        }

        // 2. Build Seat List
        List<SeatInfo> seatInfos = seats.stream()
                .map(s -> new SeatInfo(s.getId(), s.getSeatLabel(), s.getSeatNumber()))
                .sorted(Comparator.comparing(SeatInfo::label).thenComparingInt(SeatInfo::number))
                .collect(Collectors.toList());

        return new SeatRedisInfo(finalConfigs, seatInfos);
    }
}
