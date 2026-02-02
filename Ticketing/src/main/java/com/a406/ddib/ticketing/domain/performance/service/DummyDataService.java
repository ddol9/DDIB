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
import com.a406.ddib.ticketing.domain.performance.model.enums.PerformanceCategory;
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
            // 1. [Booking Now] Category: MUSICAL
            // Booking: 2026-01-15 ~ 2026-02-10 (Now: 2026-01-28)
            new PerformanceData(
                PerformanceCategory.MUSICAL,  "시카고", "화려한 재즈와 풍자의 무대",
                LocalDate.of(2026, 2, 15), LocalDate.of(2026, 3, 15), 4,
                "https://i.namu.wiki/i/0tPJzm4pdNN2_LenyFXH3MsL7Qa-vbxhwDEJac3fzsNqLlm8Kv-QFGyHsqug8RIbM9iK_DwvxtMqw8JL0b6NbQ.webp",
                LocalDateTime.of(2026, 1, 15, 11, 0, 0), LocalDateTime.of(2026, 2, 10, 23, 59, 59),
                List.of(
                    new OptionData(LocalDateTime.of(2026, 2, 15, 14, 0), 1),
                    new OptionData(LocalDateTime.of(2026, 2, 17, 14, 0), 1),
                    new OptionData(LocalDateTime.of(2026, 2, 17, 19, 0), 2),
                    new OptionData(LocalDateTime.of(2026, 2, 18, 14, 0), 1),
                    new OptionData(LocalDateTime.of(2026, 2, 18, 19, 0), 2),
                    new OptionData(LocalDateTime.of(2026, 2, 19, 14, 0), 1),
                    new OptionData(LocalDateTime.of(2026, 2, 19, 19, 0), 2),
                    new OptionData(LocalDateTime.of(2026, 2, 20, 14, 0), 1),
                    new OptionData(LocalDateTime.of(2026, 2, 20, 19, 0), 2),
                    new OptionData(LocalDateTime.of(2026, 2, 21, 14, 0), 1),
                    new OptionData(LocalDateTime.of(2026, 2, 21, 19, 0), 2),
                    new OptionData(LocalDateTime.of(2026, 2, 22, 14, 0), 1),
                    new OptionData(LocalDateTime.of(2026, 2, 24, 14, 0), 1),
                    new OptionData(LocalDateTime.of(2026, 2, 24, 19, 0), 2),
                    new OptionData(LocalDateTime.of(2026, 2, 25, 14, 0), 1),
                    new OptionData(LocalDateTime.of(2026, 2, 25, 19, 0), 2),
                    new OptionData(LocalDateTime.of(2026, 2, 26, 14, 0), 1),
                    new OptionData(LocalDateTime.of(2026, 2, 26, 19, 0), 2),
                    new OptionData(LocalDateTime.of(2026, 2, 27, 14, 0), 1),
                    new OptionData(LocalDateTime.of(2026, 2, 27, 19, 0), 2),
                    new OptionData(LocalDateTime.of(2026, 2, 28, 14, 0), 1),
                    new OptionData(LocalDateTime.of(2026, 2, 28, 19, 0), 2),
                    new OptionData(LocalDateTime.of(2026, 3, 1, 14, 0), 1),
                    new OptionData(LocalDateTime.of(2026, 3, 3, 14, 0), 1),
                    new OptionData(LocalDateTime.of(2026, 3, 3, 19, 0), 2),
                    new OptionData(LocalDateTime.of(2026, 3, 4, 14, 0), 1),
                    new OptionData(LocalDateTime.of(2026, 3, 4, 19, 0), 2),
                    new OptionData(LocalDateTime.of(2026, 3, 5, 14, 0), 1),
                    new OptionData(LocalDateTime.of(2026, 3, 5, 19, 0), 2),
                    new OptionData(LocalDateTime.of(2026, 3, 6, 14, 0), 1),
                    new OptionData(LocalDateTime.of(2026, 3, 6, 19, 0), 2),
                    new OptionData(LocalDateTime.of(2026, 3, 7, 14, 0), 1),
                    new OptionData(LocalDateTime.of(2026, 3, 7, 19, 0), 2),
                    new OptionData(LocalDateTime.of(2026, 3, 8, 14, 0), 1),
                    new OptionData(LocalDateTime.of(2026, 3, 10, 14, 0), 1),
                    new OptionData(LocalDateTime.of(2026, 3, 10, 19, 0), 2),
                    new OptionData(LocalDateTime.of(2026, 3, 11, 14, 0), 1),
                    new OptionData(LocalDateTime.of(2026, 3, 11, 19, 0), 2),
                    new OptionData(LocalDateTime.of(2026, 3, 12, 14, 0), 1),
                    new OptionData(LocalDateTime.of(2026, 3, 12, 19, 0), 2),
                    new OptionData(LocalDateTime.of(2026, 3, 13, 14, 0), 1),
                    new OptionData(LocalDateTime.of(2026, 3, 13, 19, 0), 2),
                    new OptionData(LocalDateTime.of(2026, 3, 14, 14, 0), 1),
                    new OptionData(LocalDateTime.of(2026, 3, 14, 19, 0), 2),
                    new OptionData(LocalDateTime.of(2026, 3, 15, 14, 0), 1)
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
            // 2. [Booking Now] Category: CONCERT
            // Booking: 2026-01-20 ~ 2026-01-30
<<<<<<< Updated upstream
=======
                new PerformanceData(
                    PerformanceCategory.CONCERT,
                    "ILLIT LIVE ‘PRESS START♥︎’ in SEOUL",
                    "아일릿 첫 투어 서울 공연",
                    LocalDate.of(2026, 3, 14),
                    LocalDate.of(2026, 3, 15),
                    /* maxTicketsPerUser */ 2, // ⚠️ 공지에 제한 수량 없음: 너희 기본 정책값으로 바꿔
                    "https://69682e9fd214301950edb051.imgix.net/ilit.gif",
                    LocalDateTime.of(2026, 2, 25, 20, 0, 0),      // 일반 예매일
                    LocalDateTime.of(2026, 3, 15, 23, 59, 59),     // ⚠️ 종료는 공지에 없음: 내부 규칙으로
                    List.of(
                        new OptionData(LocalDateTime.of(2026, 3, 14, 18, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 3, 15, 17, 0), 1)
                    ),
                    List.of(
                        new PriceData("MG", "M&G석", 253000),
                        new PriceData("SC", "SOUND CHECK석", 220000),
                        new PriceData("GEN", "일반석", 165000)
                    )
                ),

                // 3. [Ended] Category
                new PerformanceData(
                    PerformanceCategory.MUSICAL,
                    "뮤지컬 〈은밀하게 위대하게:THE LAST〉 - 10주년 기념 공연",
                    "10주년 기념 공연",
                    LocalDate.of(2026, 1, 30),
                    LocalDate.of(2026, 4, 26),
                    4, // (주의) 이 값이 '러닝타임'이 아니면 기존 정책대로 유지
                    "https://69682e9fd214301950edb051.imgix.net/10th.gif",
                    LocalDateTime.of(2025, 12, 15, 14, 0, 0),      // 1차 티켓오픈
                    LocalDateTime.of(2026, 2, 18, 23, 59, 59),      // (공지엔 종료시각 없음) 1차 오픈기간 끝으로 임의 설정
                    List.of(
                            new OptionData(LocalDateTime.of(2026, 1, 30, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 1, 31, 14, 0), 1),
                            new OptionData(LocalDateTime.of(2026, 1, 31, 18, 30), 2),
                            new OptionData(LocalDateTime.of(2026, 2, 1, 14, 0), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 1, 18, 30), 2),
                            new OptionData(LocalDateTime.of(2026, 2, 3, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 4, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 5, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 6, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 7, 14, 0), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 7, 18, 30), 2),
                            new OptionData(LocalDateTime.of(2026, 2, 8, 14, 0), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 8, 18, 30), 2),
                            new OptionData(LocalDateTime.of(2026, 2, 10, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 11, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 12, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 13, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 14, 14, 0), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 14, 18, 30), 2),
                            new OptionData(LocalDateTime.of(2026, 2, 15, 14, 0), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 15, 18, 30), 2),
                            new OptionData(LocalDateTime.of(2026, 2, 17, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 18, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 19, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 20, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 21, 14, 0), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 21, 18, 30), 2),
                            new OptionData(LocalDateTime.of(2026, 2, 22, 14, 0), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 22, 18, 30), 2),
                            new OptionData(LocalDateTime.of(2026, 2, 24, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 25, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 26, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 27, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 28, 14, 0), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 28, 18, 30), 2),
                            new OptionData(LocalDateTime.of(2026, 3, 1, 14, 0), 1),
                            new OptionData(LocalDateTime.of(2026, 3, 1, 18, 30), 2),
                            new OptionData(LocalDateTime.of(2026, 3, 3, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 3, 4, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 3, 5, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 3, 6, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 3, 7, 14, 0), 1),
                            new OptionData(LocalDateTime.of(2026, 3, 7, 18, 30), 2),
                            new OptionData(LocalDateTime.of(2026, 3, 8, 14, 0), 1),
                            new OptionData(LocalDateTime.of(2026, 3, 8, 18, 30), 2),
                            new OptionData(LocalDateTime.of(2026, 3, 10, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 3, 11, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 3, 12, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 3, 13, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 3, 14, 14, 0), 1),
                            new OptionData(LocalDateTime.of(2026, 3, 14, 18, 30), 2),
                            new OptionData(LocalDateTime.of(2026, 3, 15, 14, 0), 1),
                            new OptionData(LocalDateTime.of(2026, 3, 15, 18, 30), 2),
                            new OptionData(LocalDateTime.of(2026, 3, 17, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 3, 18, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 3, 19, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 3, 20, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 3, 21, 14, 0), 1),
                            new OptionData(LocalDateTime.of(2026, 3, 21, 18, 30), 2),
                            new OptionData(LocalDateTime.of(2026, 3, 22, 14, 0), 1),
                            new OptionData(LocalDateTime.of(2026, 3, 22, 18, 30), 2),
                            new OptionData(LocalDateTime.of(2026, 3, 24, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 3, 25, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 3, 26, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 3, 27, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 3, 28, 14, 0), 1),
                            new OptionData(LocalDateTime.of(2026, 3, 28, 18, 30), 2),
                            new OptionData(LocalDateTime.of(2026, 3, 29, 14, 0), 1),
                            new OptionData(LocalDateTime.of(2026, 3, 29, 18, 30), 2),
                            new OptionData(LocalDateTime.of(2026, 3, 31, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 4, 1, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 4, 2, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 4, 3, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 4, 4, 14, 0), 1),
                            new OptionData(LocalDateTime.of(2026, 4, 4, 18, 30), 2),
                            new OptionData(LocalDateTime.of(2026, 4, 5, 14, 0), 1),
                            new OptionData(LocalDateTime.of(2026, 4, 5, 18, 30), 2),
                            new OptionData(LocalDateTime.of(2026, 4, 7, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 4, 8, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 4, 9, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 4, 10, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 4, 11, 14, 0), 1),
                            new OptionData(LocalDateTime.of(2026, 4, 11, 18, 30), 2),
                            new OptionData(LocalDateTime.of(2026, 4, 12, 14, 0), 1),
                            new OptionData(LocalDateTime.of(2026, 4, 12, 18, 30), 2),
                            new OptionData(LocalDateTime.of(2026, 4, 14, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 4, 15, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 4, 16, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 4, 17, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 4, 18, 14, 0), 1),
                            new OptionData(LocalDateTime.of(2026, 4, 18, 18, 30), 2),
                            new OptionData(LocalDateTime.of(2026, 4, 19, 14, 0), 1),
                            new OptionData(LocalDateTime.of(2026, 4, 19, 18, 30), 2),
                            new OptionData(LocalDateTime.of(2026, 4, 21, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 4, 22, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 4, 23, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 4, 24, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 4, 25, 14, 0), 1),
                            new OptionData(LocalDateTime.of(2026, 4, 25, 18, 30), 2),
                            new OptionData(LocalDateTime.of(2026, 4, 26, 14, 0), 1),
                            new OptionData(LocalDateTime.of(2026, 4, 26, 18, 30), 2)
                    ),
                    List.of(
                        new PriceData("VIP", "VIP석", 130000),
                        new PriceData("R", "R석", 110000),
                        new PriceData("S", "S석", 80000),
                        new PriceData("A", "A석", 60000)
                    )
                ),


        // 4. [Ended] Category: MUSICAL
             // Ended: 2025-11-30
                new PerformanceData(
                    PerformanceCategory.MUSICAL,
                    "뮤지컬 〈위키드〉 내한공연 - 대구",
                    "꿈과 희망을 노래하는 라이선스 뮤지컬",
                    LocalDate.of(2026, 2, 1),   // 실제 시작일로 교체
                    LocalDate.of(2026, 2, 28),  // 실제 종료일로 교체
                    4, // 예: 최대 판매 수량 (프로젝트 정책에 따라)
                    "https://69682e9fd214301950edb051.imgix.net/wik.gif",
                    LocalDateTime.of(2025, 12, 1, 10, 0, 0),  // 예매 시작(실제 오픈일 필요 확인)
                    LocalDateTime.of(2026, 2, 28, 23, 59, 59),
                    List.of(
                            new OptionData(LocalDateTime.of(2026, 2, 5, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 6, 19, 30), 1),

                            new OptionData(LocalDateTime.of(2026, 2, 7, 14, 0), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 7, 19, 0), 2),
                            new OptionData(LocalDateTime.of(2026, 2, 8, 14, 0), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 8, 19, 0), 2),

                            new OptionData(LocalDateTime.of(2026, 2, 10, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 11, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 12, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 13, 19, 30), 1),

                            new OptionData(LocalDateTime.of(2026, 2, 14, 14, 0), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 14, 19, 0), 2),
                            new OptionData(LocalDateTime.of(2026, 2, 15, 14, 0), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 15, 19, 0), 2),

                            new OptionData(LocalDateTime.of(2026, 2, 17, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 18, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 19, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 20, 19, 30), 1),

                            new OptionData(LocalDateTime.of(2026, 2, 21, 14, 0), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 21, 19, 0), 2),
                            new OptionData(LocalDateTime.of(2026, 2, 22, 14, 0), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 22, 19, 0), 2),

                            new OptionData(LocalDateTime.of(2026, 2, 24, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 25, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 26, 19, 30), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 27, 19, 30), 1),

                            new OptionData(LocalDateTime.of(2026, 2, 28, 14, 0), 1),
                            new OptionData(LocalDateTime.of(2026, 2, 28, 19, 0), 2),
                            new OptionData(LocalDateTime.of(2026, 3, 1, 14, 0), 1),
                            new OptionData(LocalDateTime.of(2026, 3, 1, 19, 0), 2)                    ),
                    List.of(
                        new PriceData("VIP", "VIP석", 190000),
                        new PriceData("R", "R석", 160000),
                        new PriceData("S", "S석", 130000),
                        new PriceData("A", "A석", 100000)
                    )
                ),

                // 5. [Booking Future] Category: MUSICAL  (뮤지컬로 분류)
                new PerformanceData(
                    PerformanceCategory.MUSICAL,
                    "〈센과 치히로의 행방불명〉 오리지널 투어 (SPIRITED AWAY)",
                    "스튜디오 지브리 명작 최초 무대화 뮤지컬",
                    LocalDate.of(2026, 1, 7),
                    LocalDate.of(2026, 3, 22),
                    180, // 러닝타임 (분)
                    "https://69682e9fd214301950edb051.imgix.net/25015528_p.gif",  // 기존 이미지 URL 유지
                    LocalDateTime.of(2025, 10, 29, 14, 0, 0),  // 예매 오픈 첫 일정 (예시)
                    LocalDateTime.of(2026, 3, 22, 23, 59, 59),  // 공연 마지막 일자까지
                    List.of(
                        new OptionData(LocalDateTime.of(2026, 1, 7, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 1, 7, 19, 30), 2),
                        new OptionData(LocalDateTime.of(2026, 1, 8, 19, 30), 1),
                        new OptionData(LocalDateTime.of(2026, 1, 9, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 1, 9, 19, 30), 2),
                        new OptionData(LocalDateTime.of(2026, 1, 10, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 1, 10, 19, 30), 2),
                        new OptionData(LocalDateTime.of(2026, 1, 11, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 1, 13, 19, 30), 1),
                        new OptionData(LocalDateTime.of(2026, 1, 14, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 1, 14, 19, 30), 2),
                        new OptionData(LocalDateTime.of(2026, 1, 15, 19, 30), 1),
                        new OptionData(LocalDateTime.of(2026, 1, 16, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 1, 16, 19, 30), 2),
                        new OptionData(LocalDateTime.of(2026, 1, 17, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 1, 17, 19, 30), 2),
                        new OptionData(LocalDateTime.of(2026, 1, 18, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 1, 20, 19, 30), 1),
                        new OptionData(LocalDateTime.of(2026, 1, 21, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 1, 21, 19, 30), 2),
                        new OptionData(LocalDateTime.of(2026, 1, 22, 19, 30), 1),
                        new OptionData(LocalDateTime.of(2026, 1, 23, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 1, 23, 19, 30), 2),
                        new OptionData(LocalDateTime.of(2026, 1, 24, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 1, 24, 19, 30), 2),
                        new OptionData(LocalDateTime.of(2026, 1, 25, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 1, 27, 19, 30), 1),
                        new OptionData(LocalDateTime.of(2026, 1, 28, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 1, 28, 19, 30), 2),
                        new OptionData(LocalDateTime.of(2026, 1, 29, 19, 30), 1),
                        new OptionData(LocalDateTime.of(2026, 1, 30, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 1, 30, 19, 30), 2),
                        new OptionData(LocalDateTime.of(2026, 1, 31, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 1, 31, 19, 30), 2),
                        new OptionData(LocalDateTime.of(2026, 2, 1, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 2, 3, 19, 30), 1),
                        new OptionData(LocalDateTime.of(2026, 2, 4, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 2, 4, 19, 30), 2),
                        new OptionData(LocalDateTime.of(2026, 2, 5, 19, 30), 1),
                        new OptionData(LocalDateTime.of(2026, 2, 6, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 2, 6, 19, 30), 2),
                        new OptionData(LocalDateTime.of(2026, 2, 7, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 2, 7, 19, 30), 2),
                        new OptionData(LocalDateTime.of(2026, 2, 8, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 2, 10, 19, 30), 1),
                        new OptionData(LocalDateTime.of(2026, 2, 11, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 2, 11, 19, 30), 2),
                        new OptionData(LocalDateTime.of(2026, 2, 12, 19, 30), 1),
                        new OptionData(LocalDateTime.of(2026, 2, 13, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 2, 13, 19, 30), 2),
                        new OptionData(LocalDateTime.of(2026, 2, 14, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 2, 14, 19, 30), 2),
                        new OptionData(LocalDateTime.of(2026, 2, 15, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 2, 17, 19, 30), 1),
                        new OptionData(LocalDateTime.of(2026, 2, 18, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 2, 18, 19, 30), 2),
                        new OptionData(LocalDateTime.of(2026, 2, 19, 19, 30), 1),
                        new OptionData(LocalDateTime.of(2026, 2, 20, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 2, 20, 19, 30), 2),
                        new OptionData(LocalDateTime.of(2026, 2, 21, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 2, 21, 19, 30), 2),
                        new OptionData(LocalDateTime.of(2026, 2, 22, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 2, 24, 19, 30), 1),
                        new OptionData(LocalDateTime.of(2026, 2, 25, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 2, 25, 19, 30), 2),
                        new OptionData(LocalDateTime.of(2026, 2, 26, 19, 30), 1),
                        new OptionData(LocalDateTime.of(2026, 2, 27, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 2, 27, 19, 30), 2),
                        new OptionData(LocalDateTime.of(2026, 2, 28, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 2, 28, 19, 30), 2),
                        new OptionData(LocalDateTime.of(2026, 3, 1, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 3, 3, 19, 30), 1),
                        new OptionData(LocalDateTime.of(2026, 3, 4, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 3, 4, 19, 30), 2),
                        new OptionData(LocalDateTime.of(2026, 3, 5, 19, 30), 1),
                        new OptionData(LocalDateTime.of(2026, 3, 6, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 3, 6, 19, 30), 2),
                        new OptionData(LocalDateTime.of(2026, 3, 7, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 3, 7, 19, 30), 2),
                        new OptionData(LocalDateTime.of(2026, 3, 8, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 3, 10, 19, 30), 1),
                        new OptionData(LocalDateTime.of(2026, 3, 11, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 3, 11, 19, 30), 2),
                        new OptionData(LocalDateTime.of(2026, 3, 12, 19, 30), 1),
                        new OptionData(LocalDateTime.of(2026, 3, 13, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 3, 13, 19, 30), 2),
                        new OptionData(LocalDateTime.of(2026, 3, 14, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 3, 14, 19, 30), 2),
                        new OptionData(LocalDateTime.of(2026, 3, 15, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 3, 17, 19, 30), 1),
                        new OptionData(LocalDateTime.of(2026, 3, 18, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 3, 18, 19, 30), 2),
                        new OptionData(LocalDateTime.of(2026, 3, 19, 19, 30), 1),
                        new OptionData(LocalDateTime.of(2026, 3, 20, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 3, 20, 19, 30), 2),
                        new OptionData(LocalDateTime.of(2026, 3, 21, 14, 0), 1),
                        new OptionData(LocalDateTime.of(2026, 3, 21, 19, 30), 2),
                        new OptionData(LocalDateTime.of(2026, 3, 22, 14, 0), 1)
                    ),
                    List.of(
                        new PriceData("OP", "OP석", 190000),
                        new PriceData("R", "R석", 190000),
                        new PriceData("S", "S석", 160000),
                        new PriceData("A", "A석", 130000),
                        new PriceData("B", "B석", 90000)
                    )
                ),
                // 6. [Booking Now] Category: SPORTS
             // Booking: 2026-01-10 ~ 2026-02-28
                new PerformanceData(
                    PerformanceCategory.CONCERT,
                    "센트럴 Cee 첫 단독 내한공연 (Central Cee)",
                    "CAN’T RUSH GREATNESS WORLD TOUR – Asia 2026",
                    LocalDate.of(2026, 3, 14),
                    LocalDate.of(2026, 3, 14),
                    1, // 티켓 1장 기준 임의 설정
                    "https://69682e9fd214301950edb051.imgix.net/snt.gif",
                    LocalDateTime.of(2026, 2, 02, 17, 0, 0), // 예매 시작 추정 (실제 페이지에서 확인 필요)
                    LocalDateTime.of(2026, 3, 14, 23, 59, 59),
                    List.of(
                        new OptionData(LocalDateTime.of(2026, 3, 14, 20, 0), 1)
                    ),
                    List.of(
                        // 아래 가격은 예시이며 실제 페이지에서 정확히 확인해서 수정해야 함
                        new PriceData("ST", "스탠딩석", 150000),
                        new PriceData("RS", "R석", 120000),
                        new PriceData("SS", "S석", 90000)
                    )
                ),
                //7
                new PerformanceData(
                    PerformanceCategory.MUSICAL,
                    "뮤지컬 〈비틀쥬스〉",
                    "150분 러닝타임, 14세 이상 관람가",
                    LocalDate.of(2025, 12, 16),
                    LocalDate.of(2026, 1, 19),
                    4,
                    "https://69682e9fd214301950edb051.imgix.net/beet_p.gif",
                    LocalDateTime.of(2025, 10, 1, 10, 0, 0),   // 예매 오픈 날짜는 실제 페이지 확인 필요
                    LocalDateTime.of(2026, 3, 22, 23, 59, 59),
                    List.of(
                        new OptionData(LocalDateTime.of(2025, 12, 16, 19, 30), 1),
                        new OptionData(LocalDateTime.of(2026, 1, 19, 23, 59), 1)
                    ),
                    List.of(
                        new PriceData("OP", "OP석", 180000),
                        new PriceData("VIP", "VIP석", 180000),
                        new PriceData("R", "R석", 150000),
                        new PriceData("S", "S석", 120000),
                        new PriceData("A", "A석", 90000)
                    )
                ),
                //8
>>>>>>> Stashed changes
            new PerformanceData(
                    PerformanceCategory.CONCERT, "2026 신년 음악회", "새해를 여는 희망의 멜로디",
                LocalDate.of(2026, 2, 5), LocalDate.of(2026, 2, 6), 2,
                "https://cdn.artinsight.co.kr/data/tmp/2212/20221227122159_fawlyqil.jpg",
                LocalDateTime.of(2026, 1, 20, 10, 0, 0), LocalDateTime.of(2026, 1, 30, 23, 59, 59),
                List.of(
                    new OptionData(LocalDateTime.of(2026, 2, 5, 19, 0), 1),
                    new OptionData(LocalDateTime.of(2026, 2, 6, 19, 0), 2)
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
            // 3. [Ended] Category: PLAY
            // Ended: 2025-12-25
            new PerformanceData(
                    PerformanceCategory.PLAY, "2025 로미오와 줄리엣", "영원한 사랑의 고전",
                LocalDate.of(2025, 12, 1), LocalDate.of(2025, 12, 25), 4,
                "https://i.namu.wiki/i/2M_l4g4i5k5j5n.jpg", // Placeholder or reuse
                LocalDateTime.of(2025, 11, 1, 10, 0, 0), LocalDateTime.of(2025, 11, 30, 23, 59, 59),
                List.of(
                    new OptionData(LocalDateTime.of(2025, 12, 24, 19, 0), 1),
                    new OptionData(LocalDateTime.of(2025, 12, 25, 14, 0), 2)
                ),
                List.of(
                     new PriceData("A", "VVIP", 90000),
                     new PriceData("B", "VVIP", 90000),
                     new PriceData("C", "VIP", 70000),
                     new PriceData("D", "VIP", 70000),
                     new PriceData("E", "VIP", 70000),
                     new PriceData("F", "R", 50000),
                     new PriceData("G", "R", 50000),
                     new PriceData("H", "R", 50000)
                )
            ),
             // 4. [Ended] Category: MUSICAL
             // Ended: 2025-11-30
             new PerformanceData(
                     PerformanceCategory.MUSICAL, "2025 캣츠 내한공연", "Memory...",
                LocalDate.of(2025, 11, 1), LocalDate.of(2025, 11, 30), 4,
                "https://i.namu.wiki/i/cats_poster.jpg", // Placeholder
                LocalDateTime.of(2025, 10, 1, 10, 0, 0), LocalDateTime.of(2025, 10, 31, 23, 59, 59),
                List.of(
                    new OptionData(LocalDateTime.of(2025, 11, 20, 19, 0), 1)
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
            // 5. [Booking Future] Category: CONCERT
            // Booking: 2026-05-01 ~
            new PerformanceData(
                    PerformanceCategory.CONCERT, "2026 썸머 페스티벌", "뜨거운 여름을 위한 준비",
                LocalDate.of(2026, 7, 20), LocalDate.of(2026, 7, 22), 4,
                "https://dgmbc.com/storage/news/2024/08/19/095713-E45B-1711-AFFE-UMINQ4GW5R3HPJBA59WO.png",
                LocalDateTime.of(2026, 6, 1, 10, 0, 0), LocalDateTime.of(2026, 7, 10, 23, 59, 59),
                List.of(
                    new OptionData(LocalDateTime.of(2026, 7, 20, 18, 0), 1)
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
            ),
             // 6. [Booking Now] Category: SPORTS
             // Booking: 2026-01-10 ~ 2026-02-28
             new PerformanceData(
                     PerformanceCategory.SPORTS, "2026 윈터 아이스쇼", "피겨 여왕의 귀환",
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 3), 4,
                "https://upload.wikimedia.org/wikipedia/commons/thumb/e/e3/Yuna_Kim_%40_Samsung_Galaxy_S8_event_in_May_2017_03.jpg/440px-Yuna_Kim_%40_Samsung_Galaxy_S8_event_in_May_2017_03.jpg",
                LocalDateTime.of(2026, 1, 10, 10, 0, 0), LocalDateTime.of(2026, 2, 28, 23, 59, 59),
                List.of(
                    new OptionData(LocalDateTime.of(2026, 3, 1, 14, 0), 1),
                    new OptionData(LocalDateTime.of(2026, 3, 2, 14, 0), 2)
                ),
                List.of(
                     new PriceData("A", "VVIP", 200000),
                     new PriceData("B", "VVIP", 200000),
                     new PriceData("C", "VIP", 150000),
                     new PriceData("D", "VIP", 150000),
                     new PriceData("E", "VIP", 150000),
                     new PriceData("F", "R", 100000),
                     new PriceData("G", "R", 100000),
                     new PriceData("H", "R", 100000)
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

    private Performance savePerformance(Venue venue, PerformanceCategory category, String title, String description,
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
    record PerformanceData(PerformanceCategory category, String title, String description,
            LocalDate startDate, LocalDate endDate, int maxTickets, String img,
            LocalDateTime bookingStart, LocalDateTime bookingEnd,
            List<OptionData> options,
            List<PriceData> prices
    ) {}

    record OptionData(LocalDateTime startAt, int order) {}

    record PriceData(String label, String type, int price) {}

    // Redis Cache Structure defined in model.redis package
}
