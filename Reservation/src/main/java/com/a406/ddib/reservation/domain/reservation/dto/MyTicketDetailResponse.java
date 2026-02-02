package com.a406.ddib.reservation.domain.reservation.dto;

import com.a406.ddib.reservation.domain.reservation.entity.Reservation;
import com.a406.ddib.reservation.domain.reservation.entity.ReservationStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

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
    private LocalDateTime performanceStartAt;
    private LocalDateTime performanceEndAt;

    // 예매 상태
    private ReservationStatus reservationStatus;

    // 좌석 정보
    private String seatLabel;
    private String seatType;
    private Integer price;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    
    // QR Token (Not persisted in DB)
    private String qrToken;

    public void setQrToken(String qrToken) {
        this.qrToken = qrToken;
    }

    public static MyTicketDetailResponse from(Reservation reservation) {
        return new MyTicketDetailResponse(
                reservation.getReservationId(),
                reservation.getReservationNo(),
                reservation.getTicketId(),
                reservation.getPerformanceId(),
                reservation.getPerformanceStartAt(),
                reservation.getPerformanceEndAt(),
                reservation.getReservationStatus(),
                reservation.getSeatLabel(),
                reservation.getSeatType(),
                reservation.getPrice(),
                reservation.getCreatedAt(),
                reservation.getUpdatedAt(),
                null // qrToken is generated in Controller
        );
    }
}
