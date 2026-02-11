package com.a406.ddib.swap.domain.swap.service;

import com.a406.ddib.swap.domain.swap.entity.Swap;
import com.a406.ddib.swap.domain.swap.entity.SwapRequest;
import com.a406.ddib.swap.domain.swap.entity.SwapStatus;
import com.a406.ddib.swap.domain.swap.repository.SwapRepository;
import com.a406.ddib.swap.domain.swap.repository.SwapRequestRepository;
import com.a406.ddib.swap.domain.swap.service.dto.SwapNoticeItem;
import com.a406.ddib.swap.domain.swap.service.dto.SwapNoticeResponse;
import com.a406.ddib.swap.domain.swap.service.dto.SwapNoticeType;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("local")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:swapdb;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "TICKETING_MOCK_MODE=SUCCESS"
})
@Transactional
class SwapNoticeServiceTest {

    private static final Long DEFAULT_PERFORMANCE_ID = 3001L;
    private static final Long DEFAULT_PERFORMANCE_OPTION_ID = 4001L;
    private static final Integer DEFAULT_SEAT_NUMBER = 1;
    private static final Integer DEFAULT_SEAT_PRICE = 100000;
    private static final String DEFAULT_SEAT_LABEL = "A-1";
    private static final String DEFAULT_SEAT_TYPE = "R";

    @Autowired
    private SwapNoticeService swapNoticeService;

    @Autowired
    private SwapRepository swapRepository;

    @Autowired
    private SwapRequestRepository swapRequestRepository;

    @Autowired
    private SwapRequestActionService swapRequestActionService;

    @Test
    void should_return_notice_items_for_user() {
        Long currentUserId = 20L;

        Swap receivedSwap = swapRepository.save(createSwap(1001L, currentUserId, SwapStatus.OPEN));
        SwapRequest receivedRequest = swapRequestRepository.save(createRequest(
                receivedSwap,
                1001L,
                1L,
                3001L,
                30L,
                DEFAULT_SEAT_LABEL,
                DEFAULT_SEAT_TYPE,
                DEFAULT_SEAT_PRICE,
                null
        ));

        Swap rejectedSwap = swapRepository.save(createSwap(1002L, 40L, SwapStatus.OPEN));
        SwapRequest rejectedRequest = swapRequestRepository.save(createRequest(
                rejectedSwap,
                1002L,
                1L,
                3002L,
                currentUserId,
                "A-2",
                "R",
                100000,
                null
        ));
        swapRequestActionService.reject(rejectedSwap.getSwapId(), rejectedRequest.getSwapRequestId(), 40L);

        Swap acceptedSwap = swapRepository.save(createSwap(1003L, 50L, SwapStatus.OPEN));
        SwapRequest acceptedRequest = swapRequestRepository.save(createRequest(
                acceptedSwap,
                1003L,
                1L,
                3003L,
                currentUserId,
                "A-3",
                "R",
                100000,
                null
        ));
        swapRequestActionService.accept(acceptedSwap.getSwapId(), acceptedRequest.getSwapRequestId(), 50L);

        SwapNoticeResponse response = swapNoticeService.getNotices(currentUserId, null, 20);

        assertThat(response.items()).hasSize(3);
        assertThat(response.hasNext()).isFalse();
        List<SwapNoticeType> types = response.items().stream()
                .map(SwapNoticeItem::type)
                .toList();
        assertThat(types).contains(
                SwapNoticeType.SWAP_REQUEST_RECEIVED,
                SwapNoticeType.SWAP_REQUEST_REJECTED,
                SwapNoticeType.SWAP_REQUEST_ACCEPTED
        );
    }

    @Test
    void should_return_cursor_when_more_than_size() {
        Long currentUserId = 21L;

        Swap receivedSwap = swapRepository.save(createSwap(2001L, currentUserId, SwapStatus.OPEN));
        swapRequestRepository.save(createRequest(
                receivedSwap,
                2001L,
                1L,
                4001L,
                31L,
                "B-1",
                "S",
                110000,
                null
        ));
        Swap rejectedSwap = swapRepository.save(createSwap(2002L, 41L, SwapStatus.OPEN));
        SwapRequest rejectedRequest = swapRequestRepository.save(createRequest(
                rejectedSwap,
                2002L,
                1L,
                4002L,
                currentUserId,
                "B-2",
                "S",
                110000,
                null
        ));
        swapRequestActionService.reject(rejectedSwap.getSwapId(), rejectedRequest.getSwapRequestId(), 41L);

        Swap acceptedSwap = swapRepository.save(createSwap(2003L, 51L, SwapStatus.OPEN));
        SwapRequest acceptedRequest = swapRequestRepository.save(createRequest(
                acceptedSwap,
                2003L,
                1L,
                4003L,
                currentUserId,
                "B-3",
                "S",
                110000,
                null
        ));
        swapRequestActionService.accept(acceptedSwap.getSwapId(), acceptedRequest.getSwapRequestId(), 51L);

        SwapNoticeResponse response = swapNoticeService.getNotices(currentUserId, null, 2);

        assertThat(response.items()).hasSize(2);
        assertThat(response.hasNext()).isTrue();
        assertThat(response.nextCursor()).isNotNull();
    }

    private Swap createSwap(Long ticketId, Long ownerUserId, SwapStatus status) {
        return Swap.create(
                ticketId,
                ownerUserId,
                DEFAULT_PERFORMANCE_ID,
                DEFAULT_PERFORMANCE_OPTION_ID,
                DEFAULT_SEAT_LABEL,
                DEFAULT_SEAT_TYPE,
                DEFAULT_SEAT_NUMBER,
                DEFAULT_SEAT_PRICE,
                status
        );
    }

    private SwapRequest createRequest(
            Swap swap,
            Long targetTicketId,
            Long offerPerformanceId,
            Long offerTicketId,
            Long offerOwnerUserId,
            String offerSeatLabel,
            String offerSeatType,
            Integer offerSeatPrice,
            String offerMessage
    ) {
        return SwapRequest.create(
                swap,
                targetTicketId,
                offerPerformanceId,
                DEFAULT_PERFORMANCE_OPTION_ID,
                offerTicketId,
                offerOwnerUserId,
                offerSeatLabel,
                offerSeatType,
                DEFAULT_SEAT_NUMBER,
                offerSeatPrice,
                offerMessage
        );
    }
}
