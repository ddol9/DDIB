package com.a406.ddib.ticketing.domain.performance.model.entity;

import com.a406.ddib.ticketing.global.model.entity.BaseTimeEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "seat", uniqueConstraints = {
        @UniqueConstraint(name = "uk_venue_seat", columnNames = {"venue_id", "seat_label"})
})
public class Seat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "seat_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "venue_id", nullable = false)
    private Venue venue;

    @Column(name = "seat_label", nullable = false)
    private String seatLabel;

    @Builder
    public Seat(Venue venue, String seatLabel) {
        this.venue = venue;
        this.seatLabel = seatLabel;
    }
}
