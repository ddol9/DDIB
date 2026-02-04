package com.a406.ddib.ticketing.domain.ticket.service;

import com.a406.ddib.ticketing.domain.seat.model.entity.Seat;
import com.a406.ddib.ticketing.domain.seat.model.repository.SeatRepository;
import com.a406.ddib.ticketing.domain.ticket.exception.TicketErrorCode;
import com.a406.ddib.ticketing.domain.ticket.model.dto.TicketSeatSnapshotResponse;
import com.a406.ddib.ticketing.domain.ticket.model.entity.Ticket;
import com.a406.ddib.ticketing.domain.ticket.model.repository.TicketRepository;
import com.a406.ddib.ticketing.global.exception.CommonErrorCode;
import com.a406.ddib.ticketing.global.exception.CustomException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TicketSeatSnapshotService {

    private final TicketRepository ticketRepository;
    private final SeatRepository seatRepository;

    public TicketSeatSnapshotResponse getSeatSnapshot(Long ticketId) {
        // 티켓 존재 확인
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new CustomException(TicketErrorCode.TICKET_NOT_FOUND));

        // 해당 티켓에 할당된 좌석 정보 조회
        Seat seat = seatRepository.findById(ticket.getSeatId())
                .orElseThrow(() -> new CustomException(CommonErrorCode.INTERNAL_SERVER_ERROR));

        // 두 정보를 합쳐 DTO로 반환
        return TicketSeatSnapshotResponse.from(ticket, seat);
    }
}
