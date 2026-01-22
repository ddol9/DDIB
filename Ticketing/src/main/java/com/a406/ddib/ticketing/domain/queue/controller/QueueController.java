package com.a406.ddib.ticketing.domain.queue.controller;

import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.a406.ddib.ticketing.domain.queue.docs.QueueApiDocs;
import com.a406.ddib.ticketing.domain.queue.model.dto.QueueStatusResponse;
import com.a406.ddib.ticketing.domain.queue.service.QueueService;

import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/queue")
@RequiredArgsConstructor
public class QueueController implements QueueApiDocs {
    
    private final QueueService queueService;

    // Register Token
    @Override
    @PostMapping("/token")
    public Mono<Boolean> registerQueue(@RequestParam String eventId, @RequestParam String userId) {
        return queueService.registerWaitQueue(eventId, userId);
    }

    // Status SSE
    @Override
    @GetMapping(value = "/status", produces = "text/event-stream")
    public Flux<ServerSentEvent<QueueStatusResponse>> getQueueStatus(@RequestParam String eventId, @RequestParam String userId) {
        return queueService.subscribe(eventId, userId);
    }
}
