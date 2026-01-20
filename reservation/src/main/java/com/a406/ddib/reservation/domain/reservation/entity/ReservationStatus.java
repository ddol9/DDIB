package com.a406.ddib.reservation.domain.reservation.entity;

public enum ReservationStatus {
    ISSUED,     // 발급됨
    USED,       // 사용됨
    CANCELLED,  // 취소됨
    EXPIRED     // 만료됨
}
