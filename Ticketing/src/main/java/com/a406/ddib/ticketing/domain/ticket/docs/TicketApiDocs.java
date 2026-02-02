package com.a406.ddib.ticketing.domain.ticket.docs;

import com.a406.ddib.ticketing.domain.ticket.model.dto.MyTicketDetailResponse;
import com.a406.ddib.ticketing.domain.ticket.model.dto.MyTicketSummaryResponse;
import com.a406.ddib.ticketing.global.exception.ErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

public final class TicketApiDocs {

    private TicketApiDocs() {
    }

    @Target(ElementType.TYPE)
    @Retention(RetentionPolicy.RUNTIME)
    @Tag(name = "Ticket", description = "내 티켓 조회 API")
    public @interface TicketTag {
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Operation(
            summary = "내 티켓 조회(목록)",
            description = "인증된 사용자 기준으로 내 티켓 목록을 조회합니다. "
                    + "필터(status, performanceId, optionId)와 페이징/정렬을 지원합니다."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "성공",
                    content = @Content(schema = @Schema(implementation = MyTicketSummaryResponse.class),
                            examples = @ExampleObject(value = TicketExamples.MY_TICKET_LIST_RESPONSE))),
            @ApiResponse(responseCode = "401", description = "인증 필요",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class),
                            examples = @ExampleObject(value = TicketExamples.ERROR_UNAUTHORIZED))),
            @ApiResponse(responseCode = "400", description = "잘못된 요청",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public @interface GetMyTickets {
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Operation(
            summary = "내 티켓 상세 조회",
            description = "티켓 ID로 내 티켓 상세를 조회합니다. 본인 티켓만 조회 가능합니다."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "성공",
                    content = @Content(schema = @Schema(implementation = MyTicketDetailResponse.class),
                            examples = @ExampleObject(value = TicketExamples.MY_TICKET_DETAIL_RESPONSE))),
            @ApiResponse(responseCode = "401", description = "인증 필요",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class),
                            examples = @ExampleObject(value = TicketExamples.ERROR_UNAUTHORIZED))),
            @ApiResponse(responseCode = "404", description = "티켓 없음",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class),
                            examples = @ExampleObject(value = TicketExamples.ERROR_NOT_FOUND)))
    })
    public @interface GetMyTicketDetail {
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Operation(
            summary = "예정/종료 공연별 내 티켓 조회(목록)",
            description = "공연 회차 시작 시간(option.startAt) 기준으로 예정/종료를 판단합니다."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "성공",
                    content = @Content(schema = @Schema(implementation = MyTicketSummaryResponse.class),
                            examples = @ExampleObject(value = TicketExamples.MY_TICKET_LIST_RESPONSE))),
            @ApiResponse(responseCode = "401", description = "인증 필요",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class),
                            examples = @ExampleObject(value = TicketExamples.ERROR_UNAUTHORIZED))),
            @ApiResponse(responseCode = "400", description = "잘못된 요청",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public @interface GetMyTicketsByPerformanceStatus {
    }
}
