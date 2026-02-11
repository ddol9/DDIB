package com.a406.ddib.reservation.domain.reservation.dto;

import java.time.LocalDateTime;

import com.a406.ddib.reservation.domain.reservation.entity.Reservation;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MyTicketDetailResponse {

    private String performanceTitle;
    private LocalDateTime performanceStartAt;
    private String venueName;
    private String seatLabel;
    private String seatType;
    private String reservationNo;
    private String qrToken;

    public static MyTicketDetailResponse from(Reservation reservation) {
        return MyTicketDetailResponse.builder()
                .performanceTitle(reservation.getPerformanceTitle())
                .performanceStartAt(reservation.getPerformanceStartAt())
                .venueName(reservation.getVenueName())
                .seatLabel(reservation.getSeatLabel())
                .seatType(reservation.getSeatType())
                .reservationNo(reservation.getReservationNo())
                // qrToken is set in Controller or Service
                .build();
    }
    
    public void setQrToken(String qrToken) {
        this.qrToken = qrToken;
    }
}
