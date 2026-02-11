package com.a406.ddib.swap.domain.swap.service;

import com.a406.ddib.swap.domain.swap.entity.Swap;
import com.a406.ddib.swap.domain.swap.entity.SwapRequest;
import com.a406.ddib.swap.domain.swap.entity.SwapRequestStatus;
import com.a406.ddib.swap.domain.swap.entity.SwapStatus;
import com.a406.ddib.swap.domain.swap.exception.SwapErrorCode;
import com.a406.ddib.swap.domain.swap.exception.SwapException;
import com.a406.ddib.swap.domain.swap.repository.SwapRepository;
import com.a406.ddib.swap.domain.swap.repository.SwapRequestRepository;
import com.a406.ddib.swap.domain.swap.service.dto.SwapRequestActionResponse;
import com.a406.ddib.swap.global.exception.ErrorCode;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
class SwapRequestAcceptServiceSuccessTest {

    private static final Long DEFAULT_PERFORMANCE_ID = 3001L;
    private static final Long DEFAULT_PERFORMANCE_OPTION_ID = 4001L;
    private static final Integer DEFAULT_SEAT_NUMBER = 1;
    private static final Integer DEFAULT_SEAT_PRICE = 100000;
    private static final String DEFAULT_SEAT_LABEL = "A-1";
    private static final String DEFAULT_SEAT_TYPE = "R";

    @Autowired
    private SwapRequestActionService swapRequestActionService;

    @Autowired
    private SwapRequestService swapRequestService;

    @Autowired
    private SwapRepository swapRepository;

    @Autowired
    private SwapRequestRepository swapRequestRepository;

    @Test
    void should_accept_request_successfully() {
        Swap swap = swapRepository.save(createSwap(201L, 10L, SwapStatus.OPEN));
        SwapRequest request = swapRequestRepository.save(createRequest(
                swap,
                201L,
                1L,
                3001L,
                20L,
                DEFAULT_SEAT_LABEL,
                DEFAULT_SEAT_TYPE,
                DEFAULT_SEAT_PRICE,
                null
        ));

        SwapRequestActionResponse response = swapRequestActionService.accept(
                swap.getSwapId(),
                request.getSwapRequestId(),
                10L
        );

        assertThat(response.requestStatus()).isEqualTo(SwapRequestStatus.ACCEPTED);
        Swap reloaded = swapRepository.findById(swap.getSwapId()).orElseThrow();
        assertThat(reloaded.getAcceptedRequestId()).isEqualTo(request.getSwapRequestId());
        assertThat(reloaded.getCompletedAt()).isNotNull();
    }

    @Test
    void should_fail_when_already_completed() {
        Swap swap = swapRepository.save(createSwap(202L, 10L, SwapStatus.OPEN));
        SwapRequest request = swapRequestRepository.save(createRequest(
                swap,
                202L,
                1L,
                3002L,
                20L,
                "A-2",
                "R",
                100000,
                null
        ));

        swapRequestActionService.accept(swap.getSwapId(), request.getSwapRequestId(), 10L);

        assertThatThrownBy(() -> swapRequestActionService.accept(
                swap.getSwapId(),
                request.getSwapRequestId(),
                10L
        )).isInstanceOf(SwapException.class)
                .extracting(ex -> ((SwapException) ex).getErrorCode())
                .isEqualTo(SwapErrorCode.SWAP_ALREADY_COMPLETED);
    }

    @Test
    void should_allow_only_one_accept_in_concurrency() throws Exception {
        Swap swap = swapRepository.save(createSwap(203L, 10L, SwapStatus.OPEN));
        SwapRequest first = swapRequestRepository.save(createRequest(
                swap,
                203L,
                1L,
                3003L,
                20L,
                "A-3",
                "R",
                100000,
                null
        ));
        SwapRequest second = swapRequestRepository.save(createRequest(
                swap,
                203L,
                1L,
                3004L,
                21L,
                "A-4",
                "R",
                100000,
                null
        ));

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        Callable<ErrorCode> task1 = () -> {
            ready.countDown();
            start.await();
            try {
                swapRequestActionService.accept(swap.getSwapId(), first.getSwapRequestId(), 10L);
                return null;
            } catch (SwapException ex) {
                return ex.getErrorCode();
            }
        };
        Callable<ErrorCode> task2 = () -> {
            ready.countDown();
            start.await();
            try {
                swapRequestActionService.accept(swap.getSwapId(), second.getSwapRequestId(), 10L);
                return null;
            } catch (SwapException ex) {
                return ex.getErrorCode();
            }
        };

        List<Future<ErrorCode>> results = new ArrayList<>();
        results.add(executor.submit(task1));
        results.add(executor.submit(task2));

        if (!ready.await(5, TimeUnit.SECONDS)) {
            executor.shutdownNow();
            throw new IllegalStateException("동시성 테스트 준비 대기 시간이 초과되었습니다.");
        }
        start.countDown();

        int successCount = 0;
        List<ErrorCode> failureCodes = new ArrayList<>();
        for (Future<ErrorCode> result : results) {
            ErrorCode errorCode = result.get(10, TimeUnit.SECONDS);
            if (errorCode == null) {
                successCount++;
            } else {
                failureCodes.add(errorCode);
            }
        }

        executor.shutdownNow();
        assertThat(successCount).isEqualTo(1);
        assertThat(failureCodes).containsExactly(SwapErrorCode.SWAP_ALREADY_COMPLETED);
        Swap reloaded = swapRepository.findById(swap.getSwapId()).orElseThrow();
        assertThat(reloaded.getAcceptedRequestId()).isIn(first.getSwapRequestId(), second.getSwapRequestId());
    }

    @Test
    void should_swap_owner_and_move_received_summary() {
        Swap targetSwap = swapRepository.save(createSwap(301L, 10L, SwapStatus.OPEN));
        SwapRequest acceptedRequest = swapRequestRepository.save(createRequest(
                targetSwap,
                301L,
                1L,
                4001L,
                20L,
                "A-10",
                "R",
                100000,
                null
        ));
        SwapRequest remainingRequest = swapRequestRepository.save(createRequest(
                targetSwap,
                301L,
                1L,
                4002L,
                21L,
                "A-11",
                "R",
                100000,
                null
        ));

        Swap offerSwap = swapRepository.save(createSwap(4001L, 20L, SwapStatus.OPEN));
        swapRequestRepository.save(createRequest(
                offerSwap,
                4001L,
                1L,
                5001L,
                30L,
                "B-1",
                "S",
                90000,
                null
        ));

        swapRequestActionService.accept(
                targetSwap.getSwapId(),
                acceptedRequest.getSwapRequestId(),
                10L
        );

        Swap updatedTargetSwap = swapRepository.findById(targetSwap.getSwapId()).orElseThrow();
        Swap updatedOfferSwap = swapRepository.findById(offerSwap.getSwapId()).orElseThrow();

        assertThat(updatedTargetSwap.getOwnerUserId()).isEqualTo(20L);
        assertThat(updatedOfferSwap.getOwnerUserId()).isEqualTo(10L);

        assertThat(swapRequestService.getReceivedSummary(10L))
                .anyMatch(summary -> summary.swapId().equals(updatedOfferSwap.getSwapId())
                        && summary.pendingCount() == 1);

        assertThat(swapRequestService.getReceivedSummary(20L))
                .anyMatch(summary -> summary.swapId().equals(updatedTargetSwap.getSwapId())
                        && summary.pendingCount() == 1
                        && summary.hasPending());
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
