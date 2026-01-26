package com.a406.ddib.queue.domain.queue.model.dto;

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
    private Long eventId;
    private Long optionId;
    private Long userId;
}
