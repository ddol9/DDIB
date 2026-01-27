package com.a406.ddib.ticketing.domain.ticket.docs;

import com.a406.ddib.ticketing.domain.ticket.model.dto.TicketSwapRequest;
import com.a406.ddib.ticketing.domain.ticket.model.dto.TicketSwapResponse;
import com.a406.ddib.ticketing.global.exception.ErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

public final class TicketSwapApiDocs {

    private TicketSwapApiDocs() {
    }

    @Target(ElementType.TYPE)
    @Retention(RetentionPolicy.RUNTIME)
    @Tag(name = "Ticket", description = "티켓 교환 API")
    public @interface TicketTag {
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Operation(
            summary = "티켓 교환 실행",
            description = "두 티켓의 소유권을 교환하고 결과를 반환합니다. "
                    + "실패 시 reason 코드(PRICE_MISMATCH/STATE_INVALID/ALREADY_TRADED/LOCK_TIMEOUT)와 "
                    + "한글 메시지(message)를 포함합니다."
    )
    @RequestBody(
            required = true,
            content = @Content(schema = @Schema(implementation = TicketSwapRequest.class),
                    examples = @ExampleObject(value = TicketSwapExamples.SWAP_REQUEST))
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "성공",
                    content = @Content(schema = @Schema(implementation = TicketSwapResponse.class),
                            examples = {
                                    @ExampleObject(name = "completed", value = TicketSwapExamples.SWAP_RESPONSE_COMPLETED),
                                    @ExampleObject(name = "rejected", value = TicketSwapExamples.SWAP_RESPONSE_REJECTED)
                            })),
            @ApiResponse(responseCode = "400", description = "잘못된 요청",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public @interface ExecuteSwap {
    }
}
