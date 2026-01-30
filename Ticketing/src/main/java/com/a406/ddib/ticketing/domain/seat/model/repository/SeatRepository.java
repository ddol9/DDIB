package com.a406.ddib.ticketing.domain.seat.model.repository;

import com.a406.ddib.ticketing.domain.seat.model.entity.Seat;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SeatRepository extends JpaRepository<Seat, Long> {
    List<Seat> findAllByVenueId(Long venueId);
}