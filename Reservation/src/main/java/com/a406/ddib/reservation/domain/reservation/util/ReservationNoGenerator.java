package com.a406.ddib.reservation.domain.reservation.util;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

// 예약 시스템에서 사용할 고유 예약 번호
public final class ReservationNoGenerator {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.BASIC_ISO_DATE;

    private ReservationNoGenerator() {
    }

    public static String generate() {
        String datePart = LocalDate.now(ZoneOffset.UTC).format(DATE_FORMATTER);
        String randomPart = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        return "R-" + datePart + "-" + randomPart;
    }
}
