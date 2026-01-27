package com.a406.ddib.queue.domain.queue.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.a406.ddib.queue.domain.queue.docs.QueueApiDocs;
import com.a406.ddib.queue.domain.queue.model.dto.QueueRequest;
import com.a406.ddib.queue.domain.queue.model.dto.QueueStatusResponse;
import com.a406.ddib.queue.domain.queue.service.QueueService;

import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@Slf4j
@RequestMapping("/api/queue")
@RequiredArgsConstructor
public class QueueController implements QueueApiDocs {
    
    private final QueueService queueService;

    // Register Token
    @Override
    @PostMapping("/in")
    public Mono<Boolean> registerQueue(@RequestBody QueueRequest request) {
        return queueService.registerWaitQueue(request.getEventId(), request.getOptionId(), request.getUserId());
    }

    // Status SSE
    @Override
    @GetMapping(value = "/status", produces = "text/event-stream")
    public Flux<ServerSentEvent<QueueStatusResponse>> getQueueStatus(@ModelAttribute QueueRequest request) {
        return queueService.subscribe(request.getEventId(), request.getOptionId(), request.getUserId());
    }
}
