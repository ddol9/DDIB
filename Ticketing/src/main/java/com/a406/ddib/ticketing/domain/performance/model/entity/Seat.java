package com.a406.ddib.ticketing.domain.performance.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "seat", uniqueConstraints = {
        @UniqueConstraint(name = "idx_venue_label_number", columnNames = {"venue_id", "seat_label", "seat_number"})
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

    @Column(name = "seat_number", nullable = false)
    private int seatNumber;

    @Builder
    public Seat(Venue venue, String seatLabel, int seatNumber) {
        this.venue = venue;
        this.seatLabel = seatLabel;
        this.seatNumber = seatNumber;
    }
}
