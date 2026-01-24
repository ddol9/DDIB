package com.a406.ddib.swap.domain.swap.docs;

import com.a406.ddib.swap.domain.swap.controller.dto.SwapRequestCreateRequest;
import com.a406.ddib.swap.domain.swap.docs.dto.SwapRequestListPageResponse;
import com.a406.ddib.swap.domain.swap.service.dto.SwapRequestCreateResponse;
import com.a406.ddib.swap.domain.swap.service.dto.SwapToggleResponse;
import com.a406.ddib.swap.global.exception.ErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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

public final class SwapApiDocs {

    private SwapApiDocs() {
    }

    @Target(ElementType.TYPE)
    @Retention(RetentionPolicy.RUNTIME)
    @Tag(name = "Swap", description = "교환 요청 API")
    public @interface SwapTag {
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Operation(
            summary = "교환 요청 토글",
            description = "특정 티켓의 교환 요청 수신 여부를 OPEN 또는 CLOSED로 변경합니다."
    )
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
            summary = "교환 요청 생성",
            description = "상대 티켓에 교환 요청을 생성합니다. (요청자는 본인의 티켓을 제안)"
    )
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
            @ApiResponse(responseCode = "409", description = "요청 불가",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public @interface CreateRequest {
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Operation(
            summary = "받은 교환 요청 목록 조회",
            description = "현재 소유한 티켓 기준으로 받은 교환 요청 목록을 페이지 형태로 조회합니다."
    )
    @Parameter(name = "page", description = "페이지 번호 (0부터 시작)", example = "0")
    @Parameter(name = "size", description = "페이지 크기", example = "20")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "성공",
                    content = @Content(schema = @Schema(implementation = SwapRequestListPageResponse.class),
                            examples = @ExampleObject(value = SwapExamples.LIST_ITEM))),
            @ApiResponse(responseCode = "400", description = "잘못된 요청",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public @interface GetReceived {
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @Operation(
            summary = "보낸 교환 요청 목록 조회",
            description = "본인이 보낸 교환 요청 목록을 페이지 형태로 조회합니다."
    )
    @Parameter(name = "page", description = "페이지 번호 (0부터 시작)", example = "0")
    @Parameter(name = "size", description = "페이지 크기", example = "20")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "성공",
                    content = @Content(schema = @Schema(implementation = SwapRequestListPageResponse.class),
                            examples = @ExampleObject(value = SwapExamples.LIST_ITEM))),
            @ApiResponse(responseCode = "400", description = "잘못된 요청",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public @interface GetSent {
    }
}
