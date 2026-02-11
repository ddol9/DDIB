package com.a406.ddib.reservation.domain.reservation.dto;

import java.time.LocalDateTime;

import com.a406.ddib.reservation.domain.reservation.entity.Reservation;
import com.a406.ddib.reservation.domain.reservation.enums.ReservationStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MyTicketListResponse {

    private Long reservationId;
    private String reservationNo;
    private Long ticketId;
    private Long performanceId;
    private Long performanceOptionId;
    private String performanceTitle;
    private String performanceImg;
    private String venueName;
    private Long ownerUserId;
    private LocalDateTime performanceStartAt;
    private LocalDateTime performanceEndAt;
    private ReservationStatus reservationStatus;
    private String seatPos; // seatLabel + "-" + seatNumber
    private String seatType;
    private Integer seatNumber;
    private Integer price;
    
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static MyTicketListResponse from(Reservation reservation) {
        return MyTicketListResponse.builder()
                .reservationId(reservation.getReservationId())
                .reservationNo(reservation.getReservationNo())
                .ticketId(reservation.getTicketId())
                .performanceId(reservation.getPerformanceId())
                .performanceOptionId(reservation.getPerformanceOptionId())
                .performanceTitle(reservation.getPerformanceTitle())
                .performanceImg(reservation.getPerformanceImg())
                .venueName(reservation.getVenueName())
                .ownerUserId(reservation.getOwnerUserId())
                .performanceStartAt(reservation.getPerformanceStartAt())
                .performanceEndAt(reservation.getPerformanceEndAt())
                .reservationStatus(reservation.getReservationStatus())
                .seatPos(reservation.getSeatLabel() + "-" + reservation.getSeatNumber())
                .seatType(reservation.getSeatType())
                .seatNumber(reservation.getSeatNumber())
                .price(reservation.getPrice())
                .createdAt(reservation.getCreatedAt())
                .updatedAt(reservation.getUpdatedAt())
                .build();
    }
}
