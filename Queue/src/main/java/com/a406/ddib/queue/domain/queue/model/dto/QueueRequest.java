package com.a406.ddib.queue.domain.queue.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class QueueRequest {
    @Schema(description = "이벤트 식별자", example = "1")
    private Long eventId;

    @Schema(description = "옵션 식별자 (회차 등)", example = "1")
    private Long optionId;

    @Schema(description = "사용자 식별자", example = "1")
    private Long userId;
}
