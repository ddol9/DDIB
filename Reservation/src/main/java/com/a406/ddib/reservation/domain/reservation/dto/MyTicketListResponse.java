package com.a406.ddib.reservation.domain.reservation.dto;

import com.a406.ddib.reservation.domain.reservation.entity.Reservation;
import com.a406.ddib.reservation.domain.reservation.entity.ReservationStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
@NoArgsConstructor
public class MyTicketListResponse {

    private Long reservationId;
    private String reservationNo;
    private Long performanceId;
    private LocalDate dateValue;
    private LocalDateTime performanceStartAt;
    private String seatLabel;
    private String seatType;
    private Integer price;
    private ReservationStatus reservationStatus;

    public static MyTicketListResponse from(Reservation reservation) {
        return new MyTicketListResponse(
                reservation.getReservationId(),
                reservation.getReservationNo(),
                reservation.getPerformanceId(),
                reservation.getDateValue(),
                reservation.getPerformanceStartAt(),
                reservation.getSeatLabel(),
                reservation.getSeatType(),
                reservation.getPrice(),
                reservation.getReservationStatus()
        );
    }
}
