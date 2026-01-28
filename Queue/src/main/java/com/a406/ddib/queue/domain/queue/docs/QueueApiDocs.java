package com.a406.ddib.queue.domain.queue.docs;

import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import com.a406.ddib.queue.domain.queue.model.dto.QueueStatusResponse;
import com.a406.ddib.queue.global.config.docs.annotation.ApiDoc;


/**
 * Queue 도메인 Swagger 문서를 메타 어노테이션으로 정의한다.
 * 컨트롤러 메서드에 붙여 사용한다.
 */
public final class QueueApiDocs {

    private QueueApiDocs() {
    }
    public static final String TAG_NAME = "QUEUE API";
    public static final String TAG_DESCRIPTION = "QUEUE서버 API";
    @Target(METHOD)
    @Retention(RUNTIME)
//    @Operation(
//            summary = "대기열 등록",
//            description = "공연/옵션 조합에 현재 사용자를 대기열에 추가합니다."
//    )
//    @RequestBody(
//            required = true,
//            content = @Content(
//                    schema = @Schema(implementation = QueueRequest.class),
//                    examples = @ExampleObject(
//                            name = "대기열 등록 요청",
//                            description = "eventId와 optionId는 필수입니다.",
//                            value = "{\"eventId\": 1, \"optionId\": 3}"
//                    )
//            )
//    )
    @ApiDoc(
            summary = "대기열 등록",
            description = "토큰에 포함된 사용자 ID를 사용해 대기열에 등록하고, Redis Sorted Set으로 순서를 관리합니다.",
            responseSchema = Boolean.class,
            responseExample = "true"
    )
    public @interface RegisterQueue {
    }

    @Target(METHOD)
    @Retention(RUNTIME)
//    @Operation(
//            summary = "대기열 상태 구독 (SSE)",
//            description = "대기 순번과 발급된 큐 토큰을 실시간으로 수신합니다. 3초마다 순번이 전송되고 토큰 발급 시 즉시 알림을 보냅니다."
//    )
//    @Tag(name = "Queue", description = "예매 대기열 관련 API")
//    @Parameters({
//            @Parameter(name = "eventId", description = "공연/이벤트 식별자", example = "1"),
//            @Parameter(name = "optionId", description = "좌석/옵션 식별자", example = "3")
//    })
    @ApiDoc(
            summary = "대기열 상태 구독 (SSE)",
            description = "event: queue-status 형태의 SSE로 순번과 발급된 queueToken을 내려줍니다. rank가 -1이면 대기열 진입 실패를 의미합니다.",
            responseSchema = QueueStatusResponse.class,
            responseExample = "{\"rank\": 12, \"queueToken\": null, \"status\": \"WAITING\"}"
    )
    public @interface GetQueueStatus {
    }
}
