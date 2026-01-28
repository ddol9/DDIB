package com.a406.ddib.ticketing.domain.performance.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.a406.ddib.ticketing.domain.performance.model.entity.Performance;
import com.a406.ddib.ticketing.domain.performance.model.entity.PerformanceOption;
import com.a406.ddib.ticketing.domain.performance.model.entity.Seat;
import com.a406.ddib.ticketing.domain.performance.model.entity.SeatTypePrice;
import com.a406.ddib.ticketing.domain.performance.model.entity.Venue;
import com.a406.ddib.ticketing.domain.performance.model.record.SeatTypeInfo;
import com.a406.ddib.ticketing.domain.performance.model.record.SeatInfo;
import com.a406.ddib.ticketing.domain.performance.model.record.SeatRedisInfo;
import com.a406.ddib.ticketing.domain.performance.model.repository.PerformanceOptionRepository;
import com.a406.ddib.ticketing.domain.performance.model.repository.PerformanceRepository;
import com.a406.ddib.ticketing.domain.performance.model.repository.SeatRepository;
import com.a406.ddib.ticketing.domain.performance.model.repository.SeatTypePriceRepository;
import com.a406.ddib.ticketing.domain.performance.model.repository.VenueRepository;
import com.a406.ddib.ticketing.global.model.constant.QueueKeyManager;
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
    private final QueueKeyManager queueKeyManager;

    @Transactional
    public void createDummyData() {
        log.info("Starting dummy data insertion...");

        // 1. Venue
        Venue seoulArtsCenter = createVenueIfAbsent("서울 예술의 전당", "서울특별시 서초구 남부순환로 2406", 2500);

        // 2. Seats (Create if not exist)
        createSeatsForSeoulArtsCenter(seoulArtsCenter);

        // 3. Performances Data Definition
        List<PerformanceData> performances = List.of(
            new PerformanceData(
                "MUSICAL", "오페라의 유령", "전설적인 뮤지컬의 귀환",
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 4, 30), 4,
                "https://i.namu.wiki/i/MRi4QNUMhWWq1Mc10JHQahMgFfZkd8NhrnkXxoppVhyrIyH2oTlfL94MJ1mDEEaMqdXihVbs61YmyT5fStY_7g.webp",
                LocalDateTime.of(2026, 2, 1, 10, 0, 0), LocalDateTime.of(2026, 2, 28, 23, 59, 59),
                List.of(
                    new OptionData(LocalDateTime.of(2026, 3, 1, 14, 0), 1),
                    new OptionData(LocalDateTime.of(2026, 3, 1, 19, 0), 2)
                ),
                List.of(
                    new PriceData("A", "VVIP", 240000),
                    new PriceData("B", "VVIP", 240000),
                    new PriceData("C", "VIP", 180000),
                    new PriceData("D", "VIP", 180000),
                    new PriceData("E", "VIP", 180000),
                    new PriceData("F", "R", 150000),
                    new PriceData("G", "R", 150000),
                    new PriceData("H", "R", 150000)
                )
            ),
            new PerformanceData(
                "CONCERT", "2026 K-POP 페스티벌", "글로벌 아이돌의 대규모 콘서트",
                LocalDate.of(2026, 5, 15), LocalDate.of(2026, 5, 17), 2,
                "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTbnaO1LI7QWYTGCvXSK6yTlsSCsxoqIqj0cA&s",
                LocalDateTime.of(2026, 4, 1, 20, 0, 0), LocalDateTime.of(2026, 5, 10, 23, 59, 59),
                List.of(
                    new OptionData(LocalDateTime.of(2026, 5, 15, 18, 0), 1),
                    new OptionData(LocalDateTime.of(2026, 5, 16, 17, 0), 2)
                ),
                List.of(
                     new PriceData("A", "VVIP", 150000),
                     new PriceData("B", "VVIP", 150000),
                     new PriceData("C", "VIP", 130000),
                     new PriceData("D", "VIP", 130000),
                     new PriceData("E", "VIP", 130000),
                     new PriceData("F", "R", 110000),
                     new PriceData("G", "R", 110000),
                     new PriceData("H", "R", 110000)
                )
            ),
             new PerformanceData(
                "PLAY", "햄릿", "셰익스피어 4대 비극의 정수",
                LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 30), 4,
                "https://contents.kyobobook.co.kr/sih/fit-in/400x0/pdt/9791191200409.jpg",
                LocalDateTime.of(2026, 10, 10, 13, 0, 0), LocalDateTime.of(2026, 11, 8, 23, 59, 59),
                List.of(
                    new OptionData(LocalDateTime.of(2026, 11, 10, 15, 0), 1),
                    new OptionData(LocalDateTime.of(2026, 11, 11, 19, 30), 2)
                ),
                List.of(
                     new PriceData("A", "VVIP", 120000),
                     new PriceData("B", "VVIP", 120000),
                     new PriceData("C", "VIP", 100000),
                     new PriceData("D", "VIP", 100000),
                     new PriceData("E", "VIP", 100000),
                     new PriceData("F", "R", 80000),
                     new PriceData("G", "R", 80000),
                     new PriceData("H", "R", 80000)
                )
            ),
             new PerformanceData(
                "MUSICAL", "레미제라블", "빅토르 위고의 걸작 뮤지컬",
                LocalDate.of(2026, 6, 1), LocalDate.of(2026, 8, 30), 4,
                "https://i.namu.wiki/i/nQQ6Xf_5VPGTTj8Mcn_gtGAIdagco6JVA0m2cQvx3k5vDfRpWbVZ_MhVu3fceEYcl3_X5cqI8-T9z_X8rk9PUw.webp",
                LocalDateTime.of(2026, 5, 1, 14, 0, 0), LocalDateTime.of(2026, 5, 31, 23, 59, 59),
                List.of(
                    new OptionData(LocalDateTime.of(2026, 6, 1, 14, 30), 1),
                    new OptionData(LocalDateTime.of(2026, 6, 2, 19, 0), 2)
                ),
                List.of(
                     new PriceData("A", "VVIP", 160000),
                     new PriceData("B", "VVIP", 160000),
                     new PriceData("C", "VIP", 140000),
                     new PriceData("D", "VIP", 140000),
                     new PriceData("E", "VIP", 140000),
                     new PriceData("F", "R", 120000),
                     new PriceData("G", "R", 120000),
                     new PriceData("H", "R", 120000)
                )
            ),
             new PerformanceData(
                "MUSICAL", "지킬 앤 하이드", "인간의 양면성을 다룬 스릴러 뮤지컬",
                LocalDate.of(2026, 10, 15), LocalDate.of(2026, 12, 31), 4,
                "https://i.namu.wiki/i/EvejpmhdIWrLWMTidwNREqKLMZSdg1aV68HvegOzsRb-FL1p_mYU7nvkNOytOFjBpw7Le3Gg-cJl6zOjanzdSA.webp",
                LocalDateTime.of(2026, 9, 15, 14, 0, 0), LocalDateTime.of(2026, 10, 10, 23, 59, 59),
                List.of(
                    new OptionData(LocalDateTime.of(2026, 10, 15, 20, 0), 1),
                    new OptionData(LocalDateTime.of(2026, 10, 16, 15, 0), 2)
                ),
                List.of(
                     new PriceData("A", "VVIP", 170000),
                     new PriceData("B", "VVIP", 170000),
                     new PriceData("C", "VIP", 150000),
                     new PriceData("D", "VIP", 150000),
                     new PriceData("E", "VIP", 150000),
                     new PriceData("F", "R", 130000),
                     new PriceData("G", "R", 130000),
                     new PriceData("H", "R", 130000)
                )
            ),
             new PerformanceData(
                "CONCERT", "아이돌 윈터 콘서트", "연말 특집 스페셜 라이브",
                LocalDate.of(2026, 12, 24), LocalDate.of(2026, 12, 25), 2,
                "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQUhEdqZ-BQ30h_QKtqBerfAQaibSdw4iVGog&s",
                LocalDateTime.of(2026, 11, 20, 20, 0, 0), LocalDateTime.of(2026, 12, 20, 23, 59, 59),
                List.of(
                    new OptionData(LocalDateTime.of(2026, 12, 24, 19, 0), 1),
                    new OptionData(LocalDateTime.of(2026, 12, 25, 18, 0), 2)
                ),
                List.of(
                     new PriceData("A", "VVIP", 130000),
                     new PriceData("B", "VVIP", 130000),
                     new PriceData("C", "VIP", 110000),
                     new PriceData("D", "VIP", 110000),
                     new PriceData("E", "VIP", 110000),
                     new PriceData("F", "R", 90000),
                     new PriceData("G", "R", 90000),
                     new PriceData("H", "R", 90000)
                )
            ),
             new PerformanceData(
                "PLAY", "고도를 기다리며", "현대 부조리 연극의 대표작",
                LocalDate.of(2026, 7, 5), LocalDate.of(2026, 7, 20), 4,
                "https://cdn.ikoreanspirit.com/news/photo/202308/73025_77008_3122.jpg",
                LocalDateTime.of(2026, 6, 5, 10, 0, 0), LocalDateTime.of(2026, 7, 1, 23, 59, 59),
                List.of(
                    new OptionData(LocalDateTime.of(2026, 7, 5, 16, 0), 1),
                    new OptionData(LocalDateTime.of(2026, 7, 5, 20, 0), 2)
                ),
                List.of(
                     new PriceData("A", "VVIP", 80000),
                     new PriceData("B", "VVIP", 80000),
                     new PriceData("C", "VIP", 60000),
                     new PriceData("D", "VIP", 60000),
                     new PriceData("E", "VIP", 60000),
                     new PriceData("F", "R", 40000),
                     new PriceData("G", "R", 40000),
                     new PriceData("H", "R", 40000)
                )
            ),
             new PerformanceData(
                "MUSICAL", "시카고", "화려한 재즈와 풍자의 무대",
                LocalDate.of(2026, 2, 15), LocalDate.of(2026, 3, 15), 4,
                "https://i.namu.wiki/i/0tPJzm4pdNN2_LenyFXH3MsL7Qa-vbxhwDEJac3fzsNqLlm8Kv-QFGyHsqug8RIbM9iK_DwvxtMqw8JL0b6NbQ.webp",
                LocalDateTime.of(2026, 1, 15, 11, 0, 0), LocalDateTime.of(2026, 2, 10, 23, 59, 59),
                List.of(
                    new OptionData(LocalDateTime.of(2026, 2, 15, 14, 0), 1),
                    new OptionData(LocalDateTime.of(2026, 2, 15, 19, 30), 2)
                ),
                List.of(
                     new PriceData("A", "VVIP", 150000),
                     new PriceData("B", "VVIP", 150000),
                     new PriceData("C", "VIP", 130000),
                     new PriceData("D", "VIP", 130000),
                     new PriceData("E", "VIP", 130000),
                     new PriceData("F", "R", 100000),
                     new PriceData("G", "R", 100000),
                     new PriceData("H", "R", 100000)
                )
            ),
             new PerformanceData(
                "CONCERT", "밴드 락 페스타", "전국 유명 인디 밴드 총집합",
                LocalDate.of(2026, 8, 20), LocalDate.of(2026, 8, 22), 4,
                "https://dgmbc.com/storage/news/2024/08/19/095713-E45B-1711-AFFE-UMINQ4GW5R3HPJBA59WO.png",
                LocalDateTime.of(2026, 7, 20, 19, 0, 0), LocalDateTime.of(2026, 8, 15, 23, 59, 59),
                List.of(
                    new OptionData(LocalDateTime.of(2026, 8, 20, 13, 0), 1),
                    new OptionData(LocalDateTime.of(2026, 8, 20, 18, 0), 2)
                ),
                List.of(
                     new PriceData("A", "VVIP", 110000),
                     new PriceData("B", "VVIP", 110000),
                     new PriceData("C", "VIP", 90000),
                     new PriceData("D", "VIP", 90000),
                     new PriceData("E", "VIP", 90000),
                     new PriceData("F", "R", 70000),
                     new PriceData("G", "R", 70000),
                     new PriceData("H", "R", 70000)
                )
            )
        );

        // 4. Create Performances, Options, and Prices
        for (PerformanceData data : performances) {
            if (checkPerformanceExists(data.title)) continue;

            Performance p = savePerformance(seoulArtsCenter, data.category, data.title, data.description,
                    data.startDate, data.endDate, data.maxTickets, data.img,
                    data.bookingStart, data.bookingEnd);

            for (PriceData pr : data.prices) {
                saveSeatTypePrice(p, pr.label, pr.type, pr.price);
            }

            for (OptionData opt : data.options) {
                saveOptionAndCache(p, opt.startAt, opt.order, data.prices);
            }
        }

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

    private void createSeats(Venue venue, String label, int start, int end) {
        for (int i = start; i <= end; i++) {
            seatRepository.save(Seat.builder()
                    .venue(venue)
                    .seatLabel(label)
                    .seatNumber(i)
                    .build());
        }
    }

    private Venue createVenueIfAbsent(String name, String address, int capacity) {
        return venueRepository.findByName(name)
                .orElseGet(() -> venueRepository.save(Venue.create(name, address, capacity)));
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

    private PerformanceOption saveOption(Performance p, LocalDateTime startAt, int order) {
        return performanceOptionRepository.save(PerformanceOption.builder()
                .performance(p)
                .startAt(startAt)
                .optionOrder(order)
                .status("ACTIVE")
                .build());
    }

    private void saveOptionAndCache(Performance p, LocalDateTime startAt, int order, List<PriceData> prices) {
        PerformanceOption option = saveOption(p, startAt, order);
        
        // Redis Caching for all seats
        List<Seat> seats = seatRepository.findAllByVenueId(p.getVenue().getId());

        // 1. Build SeatConfiguration
        // Group prices by seatType and price
        Map<String, SeatTypeInfo> configMap = new HashMap<>(); // key: type_price

        for (PriceData pd : prices) {
            String key = pd.type() + "_" + pd.price();
            configMap.computeIfAbsent(key, k -> new SeatTypeInfo(pd.type(), pd.price(), new ArrayList<>(), 0));
            SeatTypeInfo config = configMap.get(key);
            config.rows().add(pd.label());
        }

        // Calculate seatsPerRow (assuming widely used max or specific logic, here simplified to max of rows in that group)
        // Since we create seats rectangularly in createSeatsForSeoulArtsCenter, we can check the seats.
        // Actually, we can check the dummy creation logic:
        // VVIP A, B -> 1-10 (10 seats)
        // VIP C, D, E -> 1-12 (12 seats)
        // R F, G, H -> 1-14 (14 seats)
        // So we can hardcode or calculate. Calculating is safer.
        
        List<SeatTypeInfo> seatConfigurations = new ArrayList<>(configMap.values());
        for (SeatTypeInfo config : seatConfigurations) {
            int maxSeats = 0;
            for (String rowLabel : config.rows()) {
                long count = seats.stream().filter(s -> s.getSeatLabel().equals(rowLabel)).count();
                maxSeats = Math.max(maxSeats, (int) count);
            }
            // For the record, we can't easily modify the record, so we needed a mutable class or re-instantiate.
            // But wait, SeatConfig above has 'seatsPerRow' as int. I initialized it as 0.
            // Records are immutable. I should use a temporary object or just creating the list at the end.
            // Let's refactor to allow creating the final record list.
        }
        
        // Re-doing the config construction properly
        List<SeatTypeInfo> finalConfigs = new ArrayList<>();
        
        // Group by type+price
        Map<String, List<String>> typePriceToRows = new HashMap<>();
        Map<String, Integer> typePriceToPrice = new HashMap<>();
        Map<String, String> typePriceToType = new HashMap<>();

        for (PriceData pd : prices) {
            String key = pd.type() + "_" + pd.price();
            typePriceToRows.computeIfAbsent(key, k -> new ArrayList<>()).add(pd.label());
            typePriceToPrice.put(key, pd.price());
            typePriceToType.put(key, pd.type());
        }

        for (String key : typePriceToRows.keySet()) {
            List<String> rows = typePriceToRows.get(key);
            String type = typePriceToType.get(key);
            Integer price = typePriceToPrice.get(key);

            // Calculate seatsPerRow (take the first row's count as representative or max)
            int seatsPerRow = 0;
            if (!rows.isEmpty()) {
                String representativeRow = rows.get(0);
                seatsPerRow = (int) seats.stream().filter(s -> s.getSeatLabel().equals(representativeRow)).count();
            }

            finalConfigs.add(new SeatTypeInfo(type, price, rows, seatsPerRow));
        }
        
        // 2. Build Seat List
        List<SeatInfo> seatInfos = seats.stream()
                .map(s -> new SeatInfo(s.getId(), s.getSeatLabel(), s.getSeatNumber()))
                .sorted(Comparator.comparing(SeatInfo::label).thenComparingInt(SeatInfo::number))
                .collect(Collectors.toList());

        // 3. Save to Redis
        SeatRedisInfo redisInfo = new SeatRedisInfo(finalConfigs, seatInfos);
        String key = queueKeyManager.getSeatInfoKey(p.getId(), option.getId());

        try {
            String jsonValue = objectMapper.writeValueAsString(redisInfo);
            redisTemplate.opsForValue().set(key, jsonValue);
        } catch (Exception e) {
            log.error("Failed to cache seat info for key: " + key, e);
        }
    }

    private void saveSeatTypePrice(Performance p, String seatLabel, String type, int price) {
        seatTypePriceRepository.save(SeatTypePrice.builder()
                .performance(p)
                .seatLabel(seatLabel)
                .seatType(type)
                .price(price)
                .build());
    }

    // Inner Records for Data Structure
    record PerformanceData(
            String category, String title, String description,
            LocalDate startDate, LocalDate endDate, int maxTickets, String img,
            LocalDateTime bookingStart, LocalDateTime bookingEnd,
            List<OptionData> options,
            List<PriceData> prices
    ) {}

    record OptionData(LocalDateTime startAt, int order) {}

    record PriceData(String label, String type, int price) {}

    // Redis Cache Structure defined in model.redis package
}
