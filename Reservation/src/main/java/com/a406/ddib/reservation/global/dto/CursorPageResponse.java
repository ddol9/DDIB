package com.a406.ddib.reservation.global.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

/**
 * Cursor 기반 페이지네이션 응답 DTO
 *
 * @param <T> 응답 데이터 타입
 */
@Getter
@AllArgsConstructor
public class CursorPageResponse<T> {

    private List<T> content;      // 실제 데이터 목록
    private Long nextCursor;      // 다음 페이지 요청 시 사용할 cursor 값
    private boolean hasNext;      // 다음 페이지 존재 여부

    /**
     * CursorPageResponse 생성 팩토리 메서드
     *
     * @param content 데이터 목록
     * @param size    요청한 페이지 사이즈
     * @param cursorExtractor 마지막 요소에서 cursor 값을 추출하는 함수
     */
    public static <T> CursorPageResponse<T> of(
            List<T> content,
            int size,
            java.util.function.Function<T, Long> cursorExtractor) {

        boolean hasNext = content.size() > size;

        // size보다 많이 가져왔으면 마지막 하나 제거 (hasNext 판별용으로 1개 더 조회했으므로)
        List<T> result = hasNext ? content.subList(0, size) : content;

        // 다음 cursor는 마지막 요소의 ID
        Long nextCursor = result.isEmpty() ? null : cursorExtractor.apply(result.get(result.size() - 1));

        return new CursorPageResponse<>(result, nextCursor, hasNext);
    }
}
