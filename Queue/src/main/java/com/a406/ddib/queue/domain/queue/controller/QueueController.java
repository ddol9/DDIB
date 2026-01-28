package com.a406.ddib.queue.domain.queue.controller;

import com.a406.ddib.queue.global.resolver.annotation.UserId;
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

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@Slf4j
@RequestMapping("/api/queue")
@RequiredArgsConstructor
public class QueueController {
    
    private final QueueService queueService;

    // Register Token
    @QueueApiDocs.RegisterQueue
    @PostMapping("/in")
    public Mono<Boolean> registerQueue(@RequestBody @Valid QueueRequest request, @UserId Long userId) {
        log.info("pId: " + request.getPerformanceId() + " oId: "+request.getOptionId() + " userId: " + userId);
        return queueService.registerWaitQueue(request.getPerformanceId(), request.getOptionId(), userId);
    }

    // Status SSE
    @QueueApiDocs.GetQueueStatus
    @GetMapping(value = "/status", produces = "text/event-stream")
    public Flux<ServerSentEvent<QueueStatusResponse>> getQueueStatus(@ModelAttribute QueueRequest request, @UserId Long userId) {
        return queueService.subscribe(request.getPerformanceId(), request.getOptionId(), userId);
    }
}
