package com.a406.ddib.queue.domain.queue.docs;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.a406.ddib.queue.domain.queue.model.dto.QueueRequest;
import com.a406.ddib.queue.domain.queue.model.dto.QueueStatusResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.tags.Tag;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Tag(name = "Queue", description = "예매 대기열 관련 API")
public interface QueueApiDocs {

    @Operation(summary = "대기열 등록", description = "이벤트 예매를 위한 대기열에 진입(등록)합니다.")
    Mono<Boolean> registerQueue(
            @RequestBody QueueRequest request
    );

    @Operation(summary = "대기열 상태 구독 (SSE)", description = "대기열 순서 및 잔여 시간을 실시간으로 구독합니다.")
    Flux<ServerSentEvent<QueueStatusResponse>> getQueueStatus(
            @ParameterObject @ModelAttribute QueueRequest request
    );

}
