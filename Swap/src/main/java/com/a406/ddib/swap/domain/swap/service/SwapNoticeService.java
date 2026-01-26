package com.a406.ddib.swap.domain.swap.service;

import com.a406.ddib.swap.domain.swap.repository.SwapRequestRepository;
import com.a406.ddib.swap.domain.swap.service.dto.SwapNoticeEvent;
import com.a406.ddib.swap.domain.swap.service.dto.SwapNoticeItem;
import com.a406.ddib.swap.domain.swap.service.dto.SwapNoticeResponse;
import com.a406.ddib.swap.domain.swap.service.dto.SwapNoticeType;
import com.a406.ddib.swap.global.exception.CommonErrorCode;
import com.a406.ddib.swap.global.exception.CustomException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SwapNoticeService {

    private static final int DEFAULT_SIZE = 20;
    private static final int MAX_SIZE = 50;
    private static final int MULTIPLIER = 3;
    private static final String CURSOR_DELIMITER = "|";
    private static final DateTimeFormatter CURSOR_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    private final SwapRequestRepository swapRequestRepository;

    @Transactional(readOnly = true)
    public SwapNoticeResponse getNotices(Long userId, String cursor, Integer size) {
        int resolvedSize = resolveSize(size);
        SwapNoticeCursor cursorKey = parseCursor(cursor);
        int fetchLimit = resolvedSize * MULTIPLIER;

        // 3가지 종류의 알림을 각각 조회해서 하나의 리스트에 담기
        List<SwapNoticeEvent> events = new ArrayList<>();
        events.addAll(swapRequestRepository.findReceivedNotices(userId, fetchLimit));
        events.addAll(swapRequestRepository.findRejectedNotices(userId, fetchLimit));
        events.addAll(swapRequestRepository.findAcceptedNotices(userId, fetchLimit));

        // 메모리 상에서 정렬 및 필터링 (Cursor Pagination)
        List<SwapNoticeEvent> filtered = events.stream()
                .filter(event -> event.eventAt() != null)
                // 커서보다 '뒤에 있는(오래된)' 데이터만 남깁
                .filter(event -> cursorKey == null || compare(event, cursorKey) > 0)
                // 정의된 정렬 기준(시간 -> 타입 -> ID)으로 정렬
                .sorted(eventComparator())
                .collect(Collectors.toList());

        // 다음 페이지 존재 여부 확인
        boolean hasNext = filtered.size() > resolvedSize;

        // 요청한 사이즈만큼 자르기
        List<SwapNoticeEvent> page = filtered.stream()
                .limit(resolvedSize)
                .collect(Collectors.toList());

        // 응답용 Item으로 변환
        List<SwapNoticeItem> items = page.stream()
                .map(event -> toNoticeItem(event, userId))
                .collect(Collectors.toList());

        // 다음 커서 생성 (마지막 아이템 기준)
        String nextCursor = hasNext ? encodeCursor(page.get(page.size() - 1)) : null;
        return new SwapNoticeResponse(items, nextCursor, hasNext);
    }

    private int resolveSize(Integer size) {
        if (size == null) {
            return DEFAULT_SIZE;
        }
        if (size <= 0 || size > MAX_SIZE) {
            throw new CustomException(CommonErrorCode.INVALID_REQUEST);
        }
        return size;
    }

    private SwapNoticeItem toNoticeItem(SwapNoticeEvent event, Long userId) {
        Long counterpartUserId = resolveCounterpartUserId(event, userId);
        return new SwapNoticeItem(
                event.type(),
                event.eventAt(),
                event.sourceId(),
                event.swapId(),
                event.requestId(),
                event.targetTicketId(),
                event.offerTicketId(),
                counterpartUserId,
                event.performanceId(),
                event.targetSeatLabel(),
                event.targetSeatType(),
                event.targetSeatPrice(),
                event.offerSeatLabel(),
                event.offerSeatType(),
                event.offerSeatPrice()
        );
    }

    private Long resolveCounterpartUserId(SwapNoticeEvent event, Long userId) {
        if (Objects.equals(event.offerOwnerUserId(), userId)) {
            return event.targetOwnerUserId();
        }
        return event.offerOwnerUserId();
    }

    private Comparator<SwapNoticeEvent> eventComparator() {
        return Comparator
                .comparing(SwapNoticeEvent::eventAt, Comparator.reverseOrder())
                .thenComparing(SwapNoticeEvent::type)
                .thenComparing(SwapNoticeEvent::sourceId, Comparator.reverseOrder());
    }

    private int compare(SwapNoticeEvent event, SwapNoticeCursor cursor) {
        SwapNoticeEvent cursorEvent = new SwapNoticeEvent(
                cursor.type(),
                cursor.eventAt(),
                cursor.sourceId(),
                0L,
                cursor.sourceId(),
                0L,
                0L,
                0L,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );
        return eventComparator().compare(event, cursorEvent);
    }

    private SwapNoticeCursor parseCursor(String cursor) {
        if (cursor == null || cursor.isBlank()) {
            return null;
        }
        String[] parts = cursor.split("\\|", 3);
        if (parts.length != 3) {
            throw new CustomException(CommonErrorCode.INVALID_REQUEST);
        }
        try {
            LocalDateTime eventAt = LocalDateTime.parse(parts[0], CURSOR_FORMATTER);
            SwapNoticeType type = SwapNoticeType.valueOf(parts[1]);
            Long sourceId = Long.parseLong(parts[2]);
            return new SwapNoticeCursor(eventAt, type, sourceId);
        } catch (DateTimeParseException | IllegalArgumentException ex) {
            throw new CustomException(CommonErrorCode.INVALID_REQUEST);
        }
    }

    private String encodeCursor(SwapNoticeEvent event) {
        return event.eventAt().format(CURSOR_FORMATTER)
                + CURSOR_DELIMITER
                + event.type().name()
                + CURSOR_DELIMITER
                + event.sourceId();
    }

    private record SwapNoticeCursor(LocalDateTime eventAt, SwapNoticeType type, Long sourceId) {
    }
}
