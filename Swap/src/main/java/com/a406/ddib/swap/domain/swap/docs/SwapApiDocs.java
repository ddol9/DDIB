package com.a406.ddib.swap.domain.swap.docs;

import com.a406.ddib.swap.domain.swap.controller.dto.SwapRequestActionRequest;
import com.a406.ddib.swap.domain.swap.controller.dto.SwapRequestCreateRequest;
import com.a406.ddib.swap.domain.swap.service.dto.SwapReceivedSummaryItem;
import com.a406.ddib.swap.domain.swap.service.dto.SwapNoticeResponse;
import com.a406.ddib.swap.domain.swap.service.dto.SwapRequestActionResponse;
import com.a406.ddib.swap.domain.swap.service.dto.SwapRequestCreateResponse;
import com.a406.ddib.swap.domain.swap.service.dto.SwapRequestListItem;
import com.a406.ddib.swap.domain.swap.service.dto.SwapSeatStatusResponse;
import com.a406.ddib.swap.domain.swap.service.dto.SwapToggleResponse;
import com.a406.ddib.swap.global.exception.ErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

public final class SwapApiDocs {

    private SwapApiDocs() {
    }

    @Target(ElementType.TYPE)
    @Retention(RetentionPolicy.RUNTIME)
    @Tag(name = "Swap", description = "좌석 교환 API")
    public @interface SwapTag {
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Operation(
            summary = "좌석 교환 토글 변경",
            description = "지정한 티켓의 교환 상태를 OPEN 또는 CLOSED로 변경한다."
    )
    @Parameter(name = "X-User-Id", in = ParameterIn.HEADER, required = true, description = "요청 사용자 ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "성공",
                    content = @Content(schema = @Schema(implementation = SwapToggleResponse.class),
                            examples = @ExampleObject(value = SwapExamples.TOGGLE_RESPONSE))),
            @ApiResponse(responseCode = "400", description = "잘못된 요청",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public @interface Toggle {
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Operation(
            summary = "좌석 교환 토글 상태 조회",
            description = "ticketId로 현재 토글 상태(OPEN/CLOSED)를 조회한다."
    )
    @Parameter(name = "X-User-Id", in = ParameterIn.HEADER, required = true, description = "요청 사용자 ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "성공",
                    content = @Content(schema = @Schema(implementation = SwapToggleResponse.class),
                            examples = @ExampleObject(value = SwapExamples.TOGGLE_STATUS_RESPONSE))),
            @ApiResponse(responseCode = "403", description = "권한 없음",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public @interface ToggleStatus {
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Operation(
            summary = "교환 요청 생성",
            description = "내 티켓으로 상대 티켓에 교환 요청을 생성한다."
    )
    @Parameter(name = "X-User-Id", in = ParameterIn.HEADER, required = true, description = "요청 사용자 ID")
    @RequestBody(
            required = true,
            content = @Content(schema = @Schema(implementation = SwapRequestCreateRequest.class),
                    examples = @ExampleObject(value = SwapExamples.CREATE_REQUEST))
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "성공",
                    content = @Content(schema = @Schema(implementation = SwapRequestCreateResponse.class),
                            examples = @ExampleObject(value = SwapExamples.CREATE_RESPONSE))),
            @ApiResponse(responseCode = "400", description = "잘못된 요청",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "교환 제한",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public @interface CreateRequest {
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Operation(
            summary = "받은 요청 요약 조회",
            description = "내 티켓별로 받은 교환 요청 요약을 조회한다."
    )
    @Parameter(name = "X-User-Id", in = ParameterIn.HEADER, required = true, description = "요청 사용자 ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "성공",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = SwapReceivedSummaryItem.class)),
                            examples = @ExampleObject(value = SwapExamples.RECEIVED_SUMMARY))),
            @ApiResponse(responseCode = "400", description = "잘못된 요청",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public @interface GetReceived {
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Operation(
            summary = "받은 요청 상세 조회",
            description = "swapId 기준으로 받은 교환 요청 목록을 조회한다."
    )
    @Parameter(name = "X-User-Id", in = ParameterIn.HEADER, required = true, description = "요청 사용자 ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "성공",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = SwapRequestListItem.class)),
                            examples = @ExampleObject(value = SwapExamples.RECEIVED_DETAIL))),
            @ApiResponse(responseCode = "400", description = "잘못된 요청",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public @interface GetReceivedDetail {
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Operation(
            summary = "보낸 요청 목록 조회",
            description = "내가 보낸 교환 요청 목록을 조회한다."
    )
    @Parameter(name = "X-User-Id", in = ParameterIn.HEADER, required = true, description = "요청 사용자 ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "성공",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = SwapRequestListItem.class)),
                            examples = @ExampleObject(value = SwapExamples.SENT_LIST))),
            @ApiResponse(responseCode = "400", description = "잘못된 요청",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public @interface GetSent {
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Operation(
            summary = "좌석 상태 맵 조회",
            description = "좌석 교환 라운지에서 사용할 좌석 상태(내 좌석/받은 요청/보낸 요청/교환 가능/불가능)를 조회한다."
    )
    @Parameter(name = "X-User-Id", in = ParameterIn.HEADER, required = true, description = "요청 사용자 ID")
    @Parameter(name = "performanceOptionId", in = ParameterIn.QUERY, required = false,
            description = "공연 회차 ID, 전달 시 swap과 불일치하면 400")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "성공",
                    content = @Content(schema = @Schema(implementation = SwapSeatStatusResponse.class),
                            examples = @ExampleObject(value = SwapExamples.SEAT_STATUS_RESPONSE))),
            @ApiResponse(responseCode = "400", description = "잘못된 요청",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "권한 없음",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "502", description = "Ticketing 통신 오류",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "503", description = "Ticketing 통신 오류",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public @interface GetSeatStatus {
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Operation(
            summary = "알림 조회",
            description = "받은 요청/거절/수락 알림을 조회한다."
    )
    @Parameter(name = "X-User-Id", in = ParameterIn.HEADER, required = true, description = "요청 사용자 ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "성공",
                    content = @Content(schema = @Schema(implementation = SwapNoticeResponse.class),
                            examples = @ExampleObject(value = SwapExamples.NOTICE_RESPONSE))),
            @ApiResponse(responseCode = "400", description = "잘못된 요청",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public @interface GetNotice {
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Operation(
            summary = "교환 요청 거절",
            description = "받은 교환 요청을 거절한다."
    )
    @Parameter(name = "X-User-Id", in = ParameterIn.HEADER, required = true, description = "요청 사용자 ID")
    @RequestBody(
            required = true,
            content = @Content(schema = @Schema(implementation = SwapRequestActionRequest.class),
                    examples = @ExampleObject(value = SwapExamples.ACTION_REQUEST))
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "성공",
                    content = @Content(schema = @Schema(implementation = SwapRequestActionResponse.class),
                            examples = @ExampleObject(value = SwapExamples.ACTION_REJECT_RESPONSE))),
            @ApiResponse(responseCode = "403", description = "권한 없음",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "처리 불가",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public @interface RejectRequest {
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Operation(
            summary = "교환 요청 수락",
            description = "받은 교환 요청을 수락한다."
    )
    @Parameter(name = "X-User-Id", in = ParameterIn.HEADER, required = true, description = "요청 사용자 ID")
    @RequestBody(
            required = true,
            content = @Content(schema = @Schema(implementation = SwapRequestActionRequest.class),
                    examples = @ExampleObject(value = SwapExamples.ACTION_REQUEST))
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "성공",
                    content = @Content(schema = @Schema(implementation = SwapRequestActionResponse.class),
                            examples = @ExampleObject(value = SwapExamples.ACTION_ACCEPT_RESPONSE))),
            @ApiResponse(responseCode = "403", description = "권한 없음",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "처리 불가",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public @interface AcceptRequest {
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Operation(
            summary = "교환 요청 취소",
            description = "보낸 교환 요청을 취소한다."
    )
    @Parameter(name = "X-User-Id", in = ParameterIn.HEADER, required = true, description = "요청 사용자 ID")
    @RequestBody(
            required = true,
            content = @Content(schema = @Schema(implementation = SwapRequestActionRequest.class),
                    examples = @ExampleObject(value = SwapExamples.ACTION_REQUEST))
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "성공",
                    content = @Content(schema = @Schema(implementation = SwapRequestActionResponse.class),
                            examples = @ExampleObject(value = SwapExamples.ACTION_CANCEL_RESPONSE))),
            @ApiResponse(responseCode = "403", description = "권한 없음",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "처리 불가",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public @interface CancelRequest {
    }
}