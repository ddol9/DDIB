package com.a406.ddib.queue.domain.queue.model.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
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

    @NotNull
    @Positive
    private Long performanceId;

    @NotNull
    @Positive
    private Long optionId;
}
