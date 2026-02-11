package com.a406.ddib.swap.domain.swap.service;

import com.a406.ddib.swap.domain.swap.entity.Swap;
import com.a406.ddib.swap.domain.swap.entity.SwapRequest;
import com.a406.ddib.swap.domain.swap.entity.SwapRequestStatus;
import com.a406.ddib.swap.domain.swap.entity.SwapStatus;
import com.a406.ddib.swap.domain.swap.exception.SwapErrorCode;
import com.a406.ddib.swap.domain.swap.exception.SwapException;
import com.a406.ddib.swap.domain.swap.repository.SwapRepository;
import com.a406.ddib.swap.domain.swap.repository.SwapRequestRepository;
import com.a406.ddib.swap.domain.swap.service.dto.SwapRequestCreateResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("local")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:swapdb;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Transactional
class SwapRequestServiceTest {

    private static final Long DEFAULT_PERFORMANCE_ID = 3001L;
    private static final Long DEFAULT_PERFORMANCE_OPTION_ID = 4001L;
    private static final Integer DEFAULT_SEAT_NUMBER = 1;
    private static final Integer DEFAULT_SEAT_PRICE = 100000;
    private static final String DEFAULT_SEAT_LABEL = "A-1";
    private static final String DEFAULT_SEAT_TYPE = "R";

    @Autowired
    private SwapRequestService swapRequestService;

    @Autowired
    private SwapRepository swapRepository;

    @Autowired
    private SwapRequestRepository swapRequestRepository;

    @Test
    void should_create_request_when_open() {
        Swap swap = swapRepository.save(createSwap(1001L, 10L, SwapStatus.OPEN));

        SwapRequestCreateResponse response = swapRequestService.create(
                1001L,
                null,
                2001L,
                "hello",
                20L
        );

        assertThat(response.swapId()).isEqualTo(swap.getSwapId());
        assertThat(response.requestStatus()).isEqualTo(SwapRequestStatus.PENDING);
    }

    @Test
    void should_fail_when_target_closed() {
        swapRepository.save(createSwap(1002L, 10L, SwapStatus.CLOSED));

        assertThatThrownBy(() -> swapRequestService.create(1002L, null, 2002L, null, 20L))
                .isInstanceOf(SwapException.class)
                .extracting(ex -> ((SwapException) ex).getErrorCode())
                .isEqualTo(SwapErrorCode.SWAP_TARGET_CLOSED);
    }

    @Test
    void should_fail_when_same_ticket() {
        swapRepository.save(createSwap(1003L, 10L, SwapStatus.OPEN));

        assertThatThrownBy(() -> swapRequestService.create(1003L, null, 1003L, null, 20L))
                .isInstanceOf(SwapException.class)
                .extracting(ex -> ((SwapException) ex).getErrorCode())
                .isEqualTo(SwapErrorCode.SWAP_SAME_TICKET_NOT_ALLOWED);
    }

    @Test
    void should_fail_when_duplicate_pending_request_exists() {
        Swap swap = swapRepository.save(createSwap(1004L, 10L, SwapStatus.OPEN));
        SwapRequest existing = createRequest(
                swap,
                1004L,
                null,
                2004L,
                20L,
                DEFAULT_SEAT_LABEL,
                DEFAULT_SEAT_TYPE,
                DEFAULT_SEAT_PRICE,
                null
        );
        swapRequestRepository.save(existing);

        assertThatThrownBy(() -> swapRequestService.create(1004L, null, 2004L, null, 20L))
                .isInstanceOf(SwapException.class)
                .extracting(ex -> ((SwapException) ex).getErrorCode())
                .isEqualTo(SwapErrorCode.SWAP_DUPLICATE_REQUEST);
    }

    @Test
    void should_fail_when_pending_limit_exceeded() {
        Swap swap = swapRepository.save(createSwap(1005L, 10L, SwapStatus.OPEN));
        for (int i = 0; i < 5; i++) {
            SwapRequest request = createRequest(
                    swap,
                    1005L,
                    null,
                    3000L + i,
                    20L,
                    "A-" + i,
                    "R",
                    100000,
                    null
            );
            swapRequestRepository.save(request);
        }

        assertThatThrownBy(() -> swapRequestService.create(1005L, null, 4001L, null, 20L))
                .isInstanceOf(SwapException.class)
                .extracting(ex -> ((SwapException) ex).getErrorCode())
                .isEqualTo(SwapErrorCode.SWAP_REQUEST_LIMIT_EXCEEDED);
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
