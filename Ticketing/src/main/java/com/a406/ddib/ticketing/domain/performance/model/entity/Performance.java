package com.a406.ddib.ticketing.domain.performance.model.entity;

import java.time.LocalDate;

import com.a406.ddib.ticketing.global.model.entity.BaseTimeEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "performance")
public class Performance extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "performance_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "venue_id")
    private Venue venue;

    @jakarta.persistence.Enumerated(jakarta.persistence.EnumType.STRING)
    private com.a406.ddib.ticketing.domain.performance.model.enums.PerformanceCategory category;

    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    private LocalDate startDate;

    private LocalDate endDate;

    @Column(name = "max_tickets_per_user")
    private int maxTicketsPerUser;

    @Column(name = "performance_img")
    private String performanceImg;

    @Column(name = "booking_start_at", nullable = false)
    private java.time.LocalDateTime bookingStartAt;

    @Column(name = "booking_end_at", nullable = false)
    private java.time.LocalDateTime bookingEndAt;

    @Builder(access = AccessLevel.PRIVATE)
    private Performance(Venue venue, com.a406.ddib.ticketing.domain.performance.model.enums.PerformanceCategory category, String title, String description,
                        LocalDate startDate, LocalDate endDate, int maxTicketsPerUser, String performanceImg,
                        java.time.LocalDateTime bookingStartAt, java.time.LocalDateTime bookingEndAt) {
        this.venue = venue;
        this.category = category;
        this.title = title;
        this.description = description;
        this.startDate = startDate;
        this.endDate = endDate;
        this.maxTicketsPerUser = maxTicketsPerUser;
        this.performanceImg = performanceImg;
        this.bookingStartAt = bookingStartAt;
        this.bookingEndAt = bookingEndAt;
    }

    public static Performance create(Venue venue, com.a406.ddib.ticketing.domain.performance.model.enums.PerformanceCategory category, String title, String description,
                                     LocalDate startDate, LocalDate endDate, int maxTicketsPerUser, String performanceImg,
                                     java.time.LocalDateTime bookingStartAt, java.time.LocalDateTime bookingEndAt) {
        return Performance.builder()
                .venue(venue)
                .category(category)
                .title(title)
                .description(description)
                .startDate(startDate)
                .endDate(endDate)
                .maxTicketsPerUser(maxTicketsPerUser)
                .performanceImg(performanceImg)
                .bookingStartAt(bookingStartAt)
                .bookingEndAt(bookingEndAt)
                .build();
    }
}
