package com.a406.ddib.reservation.domain.reservation.dto;

import com.a406.ddib.reservation.domain.reservation.entity.PerformanceStatus;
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
public class MyTicketDetailResponse {

    private Long reservationId;
    private String reservationNo;
    private Long ticketId;
    private Long performanceId;

    // 공연 정보
    private LocalDate dateValue;
    private LocalDateTime performanceStartAt;
    private LocalDateTime performanceEndAt;
    private PerformanceStatus performanceStatus;

    // 예매 상태
    private ReservationStatus reservationStatus;

    // 좌석 정보
    private String seatLabel;
    private String seatType;
    private Integer price;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static MyTicketDetailResponse from(Reservation reservation) {
        return new MyTicketDetailResponse(
                reservation.getReservationId(),
                reservation.getReservationNo(),
                reservation.getTicketId(),
                reservation.getPerformanceId(),
                reservation.getDateValue(),
                reservation.getPerformanceStartAt(),
                reservation.getPerformanceEndAt(),
                reservation.getPerformanceStatus(),
                reservation.getReservationStatus(),
                reservation.getSeatLabel(),
                reservation.getSeatType(),
                reservation.getPrice(),
                reservation.getCreatedAt(),
                reservation.getUpdatedAt()
        );
    }
}
