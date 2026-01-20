package com.a406.ddib.ticketing.domain.seat.contoller;

import com.a406.ddib.ticketing.domain.seat.model.dto.SeatCancelRequest;
import com.a406.ddib.ticketing.domain.seat.model.dto.SeatSelectRequest;
import com.a406.ddib.ticketing.domain.seat.service.SeatService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class SeatController {

    private final SeatService seatService;

    /**
     * [HTTP] 공연 좌석 정보 초기 조회 (GET /api/event/{eventId}/seats)
     * 페이지 최초 진입 시 전체 좌석 배치도와 현재 상태를 반환한다.
     */
    @GetMapping("/api/event/{eventId}/seats")
    public ResponseEntity<Object> getSeatList(@PathVariable Long eventId) {
        // TODO: SeatService를 통해 해당 공연의 전체 좌석 정보 및 상태(예약 가능, 선점됨 등) 조회
        Object seatList = seatService.getSeats(eventId);
        return ResponseEntity.ok(seatList);
    }

    /**
     * [WebSocket] 좌석 실시간 선점 요청 (Client -> Server)
     * 유저가 좌석을 클릭했을 때 트리거된다.
     */
    @MessageMapping("/seat/{eventId}/select")
    public void selectSeat(@DestinationVariable Long eventId,
                           @Payload SeatSelectRequest request,
                           SimpMessageHeaderAccessor headerAccessor) {
        String userId = headerAccessor.getSessionId(); // 또는 헤더의 토큰 파싱

        // TODO: 좌석 선점 로직 수행 (성공/실패 여부에 따라 응답 분기)
        seatService.occupySeat(eventId, request.seatId(), userId);
    }

    /**
     * [WebSocket] 좌석 선점 취소 요청
     * 유저가 선택한 좌석을 다시 클릭하여 취소하거나 페이지를 이탈할 때 트리거된다.
     */
    @MessageMapping("/seat/{eventId}/cancel")
    public void cancelSeat(@DestinationVariable Long eventId,
                           @Payload SeatCancelRequest request,
                           SimpMessageHeaderAccessor headerAccessor) {
        String userId = headerAccessor.getSessionId();

        // TODO: 좌석 선점 해제 로직 수행
        seatService.releaseSeat(eventId, request.seatId(), userId);
    }
}