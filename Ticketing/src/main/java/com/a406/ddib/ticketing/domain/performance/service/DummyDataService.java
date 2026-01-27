package com.a406.ddib.ticketing.domain.performance.service;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.a406.ddib.ticketing.domain.performance.model.entity.Performance;
import com.a406.ddib.ticketing.domain.performance.model.entity.PerformanceOption;
import com.a406.ddib.ticketing.domain.performance.model.entity.Seat;
import com.a406.ddib.ticketing.domain.performance.model.entity.SeatTypePrice;
import com.a406.ddib.ticketing.domain.performance.model.entity.Venue;
import com.a406.ddib.ticketing.domain.performance.model.repository.PerformanceOptionRepository;
import com.a406.ddib.ticketing.domain.performance.model.repository.PerformanceRepository;
import com.a406.ddib.ticketing.domain.performance.model.repository.SeatRepository;
import com.a406.ddib.ticketing.domain.performance.model.repository.SeatTypePriceRepository;
import com.a406.ddib.ticketing.domain.performance.model.repository.VenueRepository;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class DummyDataService {

    private final VenueRepository venueRepository;
    private final PerformanceRepository performanceRepository;
    private final PerformanceOptionRepository performanceOptionRepository;
    private final SeatTypePriceRepository seatTypePriceRepository;
    private final SeatRepository seatRepository;
    private final RedisTemplate<String, String> redisTemplate;
    private final ObjectMapper objectMapper;

    @Transactional
    public void createDummyData() {
        log.info("Starting dummy data insertion...");

        // 1. Venues
        Venue seoulArtsCenter = createVenueIfAbsent("서울 예술의 전당", "서울특별시 서초구 남부순환로 2406", 2500);
        Venue olympicGymnastics = createVenueIfAbsent("올림픽체조경기장", "서울특별시 송파구 올림픽로 424", 15000);

        // 2. Seats (Create if not exist)
        createSeatsForSeoulArtsCenter(seoulArtsCenter);
        createSeatsForOlympic(olympicGymnastics);

        // 3. Performances & Options & Redis Cache
        // Performance 1
        createPerformance1(seoulArtsCenter);
        // Performance 2
        createPerformance2(olympicGymnastics);
        // Performance 3
        createPerformance3(seoulArtsCenter);
        // Performance 4
        createPerformance4(seoulArtsCenter);
        // Performance 5
        createPerformance5(seoulArtsCenter);
        // Performance 6
        createPerformance6(olympicGymnastics);
        // Performance 7
        createPerformance7(seoulArtsCenter);
        // Performance 8
        createPerformance8(seoulArtsCenter);
        // Performance 9
        createPerformance9(olympicGymnastics);

        log.info("Dummy data insertion completed.");
    }

    private void createSeatsForSeoulArtsCenter(Venue venue) {
        if (!seatRepository.findAllByVenueId(venue.getId()).isEmpty()) return;

        // VVIP: A, B (1-10)
        createSeats(venue, "A", 1, 10);
        createSeats(venue, "B", 1, 10);
        // VIP: C, D, E (1-12)
        createSeats(venue, "C", 1, 12);
        createSeats(venue, "D", 1, 12);
        createSeats(venue, "E", 1, 12);
        // R: F, G, H (1-14)
        createSeats(venue, "F", 1, 14);
        createSeats(venue, "G", 1, 14);
        createSeats(venue, "H", 1, 14);
    }

    private void createSeatsForOlympic(Venue venue) {
        if (!seatRepository.findAllByVenueId(venue.getId()).isEmpty()) return;
        // Simple 50 seats for demo
        createSeats(venue, "A", 1, 50);
    }

    private void createSeats(Venue venue, String prefix, int start, int end) {
        for (int i = start; i <= end; i++) {
            seatRepository.save(Seat.builder()
                    .venue(venue)
                    .seatLabel(prefix + "-" + i)
                    .build());
        }
    }

    private Venue createVenueIfAbsent(String name, String address, int capacity) {
        return venueRepository.findByName(name)
                .orElseGet(() -> venueRepository.save(Venue.create(name, address, capacity)));
    }

    private void createPerformance1(Venue venue) {
        String title = "오페라의 유령";
        if (checkPerformanceExists(title)) return;

        Performance p = savePerformance(venue, "MUSICAL", title, "전설적인 뮤지컬의 귀환",
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 4, 30), 4,
                "https://i.namu.wiki/i/MRi4QNUMhWWq1Mc10JHQahMgFfZkd8NhrnkXxoppVhyrIyH2oTlfL94MJ1mDEEaMqdXihVbs61YmyT5fStY_7g.webp",
                LocalDateTime.of(2026, 2, 1, 10, 0, 0), LocalDateTime.of(2026, 2, 28, 23, 59, 59));

        PerformanceOption date1 = saveOption(p, null, "DATE", "2026-03-01", 1);
        saveOptionAndTimeCache(p, date1, "TIME", "14:00", 1);
        saveOptionAndTimeCache(p, date1, "TIME", "19:00", 2);

        saveSeatTypePrice(p, "VVIP", 240000);
        saveSeatTypePrice(p, "VIP", 180000);
        saveSeatTypePrice(p, "R", 150000);
    }

    private void createPerformance2(Venue venue) {
        String title = "2026 K-POP 페스티벌";
        if (checkPerformanceExists(title)) return;

        Performance p = savePerformance(venue, "CONCERT", title, "글로벌 아이돌의 대규모 콘서트",
                LocalDate.of(2026, 5, 15), LocalDate.of(2026, 5, 17), 2,
                "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTbnaO1LI7QWYTGCvXSK6yTlsSCsxoqIqj0cA&s",
                LocalDateTime.of(2026, 4, 1, 20, 0, 0), LocalDateTime.of(2026, 5, 10, 23, 59, 59));

        PerformanceOption date1 = saveOption(p, null, "DATE", "2026-05-15", 1);
        saveOptionAndTimeCache(p, date1, "TIME", "18:00", 1);
        PerformanceOption date2 = saveOption(p, null, "DATE", "2026-05-16", 2);
        saveOptionAndTimeCache(p, date2, "TIME", "17:00", 1);
    }

    private void createPerformance3(Venue venue) {
        String title = "햄릿";
        if (checkPerformanceExists(title)) return;

        Performance p = savePerformance(venue, "PLAY", title, "셰익스피어 4대 비극의 정수",
                LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 30), 4,
                "https://contents.kyobobook.co.kr/sih/fit-in/400x0/pdt/9791191200409.jpg",
                LocalDateTime.of(2026, 10, 10, 13, 0, 0), LocalDateTime.of(2026, 11, 8, 23, 59, 59));

        PerformanceOption date1 = saveOption(p, null, "DATE", "2026-11-10", 1);
        saveOptionAndTimeCache(p, date1, "TIME", "15:00", 1);
        PerformanceOption date2 = saveOption(p, null, "DATE", "2026-11-11", 2);
        saveOptionAndTimeCache(p, date2, "TIME", "19:30", 1);
    }

    private void createPerformance4(Venue venue) {
        String title = "레미제라블";
        if (checkPerformanceExists(title)) return;

        Performance p = savePerformance(venue, "MUSICAL", title, "빅토르 위고의 걸작 뮤지컬",
                LocalDate.of(2026, 6, 1), LocalDate.of(2026, 8, 30), 4,
                "https://i.namu.wiki/i/nQQ6Xf_5VPGTTj8Mcn_gtGAIdagco6JVA0m2cQvx3k5vDfRpWbVZ_MhVu3fceEYcl3_X5cqI8-T9z_X8rk9PUw.webp",
                LocalDateTime.of(2026, 5, 1, 14, 0, 0), LocalDateTime.of(2026, 5, 31, 23, 59, 59));

        PerformanceOption date1 = saveOption(p, null, "DATE", "2026-06-01", 1);
        saveOptionAndTimeCache(p, date1, "TIME", "14:30", 1);
        PerformanceOption date2 = saveOption(p, null, "DATE", "2026-06-02", 2);
        saveOptionAndTimeCache(p, date2, "TIME", "19:00", 1);
    }

    private void createPerformance5(Venue venue) {
        String title = "지킬 앤 하이드";
        if (checkPerformanceExists(title)) return;

        Performance p = savePerformance(venue, "MUSICAL", title, "인간의 양면성을 다룬 스릴러 뮤지컬",
                LocalDate.of(2026, 10, 15), LocalDate.of(2026, 12, 31), 4,
                "https://i.namu.wiki/i/EvejpmhdIWrLWMTidwNREqKLMZSdg1aV68HvegOzsRb-FL1p_mYU7nvkNOytOFjBpw7Le3Gg-cJl6zOjanzdSA.webp",
                LocalDateTime.of(2026, 9, 15, 14, 0, 0), LocalDateTime.of(2026, 10, 10, 23, 59, 59));

        PerformanceOption date1 = saveOption(p, null, "DATE", "2026-10-15", 1);
        saveOptionAndTimeCache(p, date1, "TIME", "20:00", 1);
        PerformanceOption date2 = saveOption(p, null, "DATE", "2026-10-16", 2);
        saveOptionAndTimeCache(p, date2, "TIME", "15:00", 1);
    }

    private void createPerformance6(Venue venue) {
        String title = "아이돌 윈터 콘서트";
        if (checkPerformanceExists(title)) return;

        Performance p = savePerformance(venue, "CONCERT", title, "연말 특집 스페셜 라이브",
                LocalDate.of(2026, 12, 24), LocalDate.of(2026, 12, 25), 2,
                "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQUhEdqZ-BQ30h_QKtqBerfAQaibSdw4iVGog&s",
                LocalDateTime.of(2026, 11, 20, 20, 0, 0), LocalDateTime.of(2026, 12, 20, 23, 59, 59));

        PerformanceOption date1 = saveOption(p, null, "DATE", "2026-12-24", 1);
        saveOptionAndTimeCache(p, date1, "TIME", "19:00", 1);
        PerformanceOption date2 = saveOption(p, null, "DATE", "2026-12-25", 2);
        saveOptionAndTimeCache(p, date2, "TIME", "18:00", 1);
    }

    private void createPerformance7(Venue venue) {
        String title = "고도를 기다리며";
        if (checkPerformanceExists(title)) return;

        Performance p = savePerformance(venue, "PLAY", title, "현대 부조리 연극의 대표작",
                LocalDate.of(2026, 7, 5), LocalDate.of(2026, 7, 20), 4,
                "https://cdn.ikoreanspirit.com/news/photo/202308/73025_77008_3122.jpg",
                LocalDateTime.of(2026, 6, 5, 10, 0, 0), LocalDateTime.of(2026, 7, 1, 23, 59, 59));

        PerformanceOption date1 = saveOption(p, null, "DATE", "2026-07-05", 1);
        saveOptionAndTimeCache(p, date1, "TIME", "16:00", 1);
        saveOptionAndTimeCache(p, date1, "TIME", "20:00", 2);
    }

    private void createPerformance8(Venue venue) {
        String title = "시카고";
        if (checkPerformanceExists(title)) return;

        Performance p = savePerformance(venue, "MUSICAL", title, "화려한 재즈와 풍자의 무대",
                LocalDate.of(2026, 2, 15), LocalDate.of(2026, 3, 15), 4,
                "https://i.namu.wiki/i/0tPJzm4pdNN2_LenyFXH3MsL7Qa-vbxhwDEJac3fzsNqLlm8Kv-QFGyHsqug8RIbM9iK_DwvxtMqw8JL0b6NbQ.webp",
                LocalDateTime.of(2026, 1, 15, 11, 0, 0), LocalDateTime.of(2026, 2, 10, 23, 59, 59));

        PerformanceOption date1 = saveOption(p, null, "DATE", "2026-02-15", 1);
        saveOptionAndTimeCache(p, date1, "TIME", "14:00", 1);
        saveOptionAndTimeCache(p, date1, "TIME", "19:30", 2);
    }

    private void createPerformance9(Venue venue) {
        String title = "밴드 락 페스타";
        if (checkPerformanceExists(title)) return;

        Performance p = savePerformance(venue, "CONCERT", title, "전국 유명 인디 밴드 총집합",
                LocalDate.of(2026, 8, 20), LocalDate.of(2026, 8, 22), 4,
                "https://dgmbc.com/storage/news/2024/08/19/095713-E45B-1711-AFFE-UMINQ4GW5R3HPJBA59WO.png",
                LocalDateTime.of(2026, 7, 20, 19, 0, 0), LocalDateTime.of(2026, 8, 15, 23, 59, 59));

        PerformanceOption date1 = saveOption(p, null, "DATE", "2026-08-20", 1);
        saveOptionAndTimeCache(p, date1, "TIME", "13:00", 1);
        saveOptionAndTimeCache(p, date1, "TIME", "18:00", 2);
    }

    private boolean checkPerformanceExists(String title) {
        return performanceRepository.findByTitle(title).isPresent();
    }

    private Performance savePerformance(Venue venue, String category, String title, String description,
                                        LocalDate startDate, LocalDate endDate, int maxTickets, String img,
                                        LocalDateTime bookingStart, LocalDateTime bookingEnd) {
        return performanceRepository.save(Performance.create(
                venue, category, title, description, startDate, endDate, maxTickets, img, bookingStart, bookingEnd
        ));
    }

    private PerformanceOption saveOption(Performance p, PerformanceOption parent, String type, String value, int order) {
        return performanceOptionRepository.save(PerformanceOption.builder()
                .performance(p)
                .parent(parent)
                .type(type)
                .value(value)
                .displayOrder(order)
                .status("ACTIVE")
                .build());
    }

    private void saveOptionAndTimeCache(Performance p, PerformanceOption parent, String type, String value, int order) {
        PerformanceOption option = saveOption(p, parent, type, value, order);
        
        // Redis Caching for all seats
        java.util.List<Seat> seats = seatRepository.findAllByVenueId(p.getVenue().getId());
        
        for (Seat seat : seats) {
            String key = String.format("seat:%d:performance:%d:option:%d", seat.getId(), p.getId(), option.getId());
            com.a406.ddib.ticketing.domain.performance.model.dto.SeatStatusRedisDto status = 
                    new com.a406.ddib.ticketing.domain.performance.model.dto.SeatStatusRedisDto("AVAILABLE", null, null);
            try {
                String jsonValue = objectMapper.writeValueAsString(status);
                redisTemplate.opsForValue().set(key, jsonValue);
            } catch (Exception e) {
                log.error("Failed to cache seat status for key: " + key, e);
            }
        }
    }

    private void saveSeatTypePrice(Performance p, String type, int price) {
        seatTypePriceRepository.save(SeatTypePrice.builder()
                .performance(p)
                .seatType(type)
                .price(price)
                .build());
    }
}
