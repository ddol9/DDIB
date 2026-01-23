package com.a406.ddib.realtime.global.util;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public final class TimeUtils {

    private static final ZoneId KOREA_ZONE = ZoneId.of("Asia/Seoul");
    private static final DateTimeFormatter ISO_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    private TimeUtils() {
    }

    public static long nowEpochMillis() {
        return Instant.now().toEpochMilli();
    }

    public static long nowEpochSeconds() {
        return Instant.now().getEpochSecond();
    }

    public static String nowIsoString() {
        return LocalDateTime.now(KOREA_ZONE).format(ISO_FORMATTER);
    }

    public static LocalDateTime fromEpochMillis(long epochMillis) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), KOREA_ZONE);
    }

    public static LocalDateTime fromEpochSeconds(long epochSeconds) {
        return LocalDateTime.ofInstant(Instant.ofEpochSecond(epochSeconds), KOREA_ZONE);
    }

    public static long calculateExpiryTime(int ttlSeconds) {
        return nowEpochSeconds() + ttlSeconds;
    }

    public static long remainingSeconds(long expiryEpochSeconds) {
        return expiryEpochSeconds - nowEpochSeconds();
    }

    public static boolean isExpired(long expiryEpochSeconds) {
        return nowEpochSeconds() >= expiryEpochSeconds;
    }
}
