package com.a406.ddib.ticketing.domain.ticket.service;

import java.time.Clock;
import java.time.LocalDateTime;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.a406.ddib.ticketing.domain.ticket.exception.TicketErrorCode;
import com.a406.ddib.ticketing.domain.ticket.model.dto.MyTicketDetailResponse;
import com.a406.ddib.ticketing.domain.ticket.model.dto.MyTicketSummaryResponse;
import com.a406.ddib.ticketing.domain.ticket.model.dto.TicketPerformanceStatus;
import com.a406.ddib.ticketing.domain.ticket.model.entity.TicketStatus;
import com.a406.ddib.ticketing.domain.ticket.model.repository.TicketRepository;
import com.a406.ddib.ticketing.global.exception.CommonErrorCode;
import com.a406.ddib.ticketing.global.exception.CustomException;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TicketService {

    private static final String SORT_ISSUED_AT = "issuedAt";
    private static final String SORT_CREATED_AT = "createdAt";

    private final TicketRepository ticketRepository;
    private final Clock clock;

    public Page<MyTicketSummaryResponse> getMyTickets(Long userId, int page, int size, String sort,
                                                      TicketStatus status, Long performanceId, Long optionId) {
        validateUserId(userId);
        PageRequest pageable = PageRequest.of(page, size, parseSort(sort));

        return ticketRepository.findMyTickets(userId, status, performanceId, optionId, pageable)
                .map(MyTicketSummaryResponse::from);
    }

    public MyTicketDetailResponse getMyTicketDetail(Long userId, Long ticketId) {
        validateUserId(userId);

        return ticketRepository.findMyTicketDetail(ticketId, userId)
                .map(MyTicketDetailResponse::from)
                .orElseThrow(() -> new CustomException(TicketErrorCode.TICKET_NOT_FOUND));
    }

    public Page<MyTicketSummaryResponse> getMyTicketsByPerformanceStatus(Long userId, TicketPerformanceStatus status,
                                                                         int page, int size, String sort,
                                                                         TicketStatus ticketStatus) {
        validateUserId(userId);
        boolean upcoming = resolveUpcoming(status);
        PageRequest pageable = PageRequest.of(page, size, parseSort(sort));
        LocalDateTime now = LocalDateTime.now(clock);

        return ticketRepository.findMyTicketsByPerformanceStatus(userId, ticketStatus, upcoming, now, pageable)
                .map(MyTicketSummaryResponse::from);
    }

    private void validateUserId(Long userId) {
        if (userId == null) {
            throw new CustomException(CommonErrorCode.UNAUTHORIZED);
        }
    }

    private Sort parseSort(String sort) {
        if (sort == null || sort.isBlank()) {
            return Sort.by(Sort.Direction.DESC, SORT_CREATED_AT);
        }
        String[] parts = sort.split(",");
        if (parts.length == 0) {
            return Sort.by(Sort.Direction.DESC, SORT_CREATED_AT);
        }
        String field = parts[0].trim();
        Sort.Direction direction = Sort.Direction.DESC;
        if (parts.length > 1) {
            direction = Sort.Direction.fromString(parts[1].trim());
        }
        if (SORT_ISSUED_AT.equals(field)) {
            return Sort.by(direction, SORT_CREATED_AT);
        }
        if (SORT_CREATED_AT.equals(field) || "price".equals(field) || "status".equals(field)) {
            return Sort.by(direction, field);
        }
        throw new CustomException(CommonErrorCode.INVALID_REQUEST);
    }

    private boolean resolveUpcoming(TicketPerformanceStatus status) {
        if (status == null) {
            throw new CustomException(CommonErrorCode.INVALID_REQUEST);
        }
        return status == TicketPerformanceStatus.UPCOMING;
    }
}
