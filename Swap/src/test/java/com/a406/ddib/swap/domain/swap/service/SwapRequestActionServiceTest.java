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
import com.a406.ddib.swap.global.exception.CustomException;
import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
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
class SwapRequestActionServiceTest {

    private static final Long DEFAULT_PERFORMANCE_ID = 3001L;
    private static final Long DEFAULT_PERFORMANCE_OPTION_ID = 4001L;
    private static final Integer DEFAULT_SEAT_NUMBER = 1;
    private static final Integer DEFAULT_SEAT_PRICE = 100000;
    private static final String DEFAULT_SEAT_LABEL = "A-1";
    private static final String DEFAULT_SEAT_TYPE = "R";

    @Autowired
    private SwapRequestActionService swapRequestActionService;

    @Autowired
    private SwapRepository swapRepository;

    @Autowired
    private SwapRequestRepository swapRequestRepository;

    @Autowired
    private EntityManager entityManager;

    // 성공: 글 주인이 요청을 거절했을 때 -> REJECTED 상태 확인
    @Test
    void should_reject_request_when_owner() {
        Swap swap = swapRepository.save(createSwap(101L, 10L, SwapStatus.OPEN));
        SwapRequest request = swapRequestRepository.save(createRequest(
                swap,
                101L,
                1L,
                2001L,
                20L,
                DEFAULT_SEAT_LABEL,
                DEFAULT_SEAT_TYPE,
                DEFAULT_SEAT_PRICE,
                null
        ));

        SwapRequestActionResponse response = swapRequestActionService.reject(
                swap.getSwapId(),
                request.getSwapRequestId(),
                10L
        );

        assertThat(response.requestStatus()).isEqualTo(SwapRequestStatus.REJECTED);
    }

    // 성공: 신청자가 요청을 취소했을 때 -> CANCELED 상태 확인
    @Test
    void should_cancel_request_when_sender() {
        Swap swap = swapRepository.save(createSwap(102L, 10L, SwapStatus.OPEN));
        SwapRequest request = swapRequestRepository.save(createRequest(
                swap,
                102L,
                1L,
                2002L,
                20L,
                "A-2",
                "R",
                100000,
                null
        ));

        SwapRequestActionResponse response = swapRequestActionService.cancel(
                swap.getSwapId(),
                request.getSwapRequestId(),
                20L
        );

        assertThat(response.requestStatus()).isEqualTo(SwapRequestStatus.CANCELED);
    }

    // 실패: 요청 ID는 맞지만 다른 Swap 글에 속해있을 때 -> 404 에러
    @Test
    void should_fail_when_request_not_in_swap() {
        Swap swap = swapRepository.save(createSwap(103L, 10L, SwapStatus.OPEN));
        SwapRequest request = swapRequestRepository.save(createRequest(
                swap,
                103L,
                1L,
                2003L,
                20L,
                "A-3",
                "R",
                100000,
                null
        ));

        assertThatThrownBy(() -> swapRequestActionService.reject(
                999L,
                request.getSwapRequestId(),
                10L
        )).isInstanceOf(SwapException.class)
                .extracting(ex -> ((SwapException) ex).getErrorCode())
                .isEqualTo(SwapErrorCode.SWAP_REQUEST_NOT_FOUND);
    }

    // 실패: 글 주인이 아닌 제3자가 거절하려고 할 때 -> 403 Forbidden
    @Test
    void should_fail_when_not_owner_for_reject() {
        Swap swap = swapRepository.save(createSwap(104L, 10L, SwapStatus.OPEN));
        SwapRequest request = swapRequestRepository.save(createRequest(
                swap,
                104L,
                1L,
                2004L,
                20L,
                "A-4",
                "R",
                100000,
                null
        ));

        assertThatThrownBy(() -> swapRequestActionService.reject(
                swap.getSwapId(),
                request.getSwapRequestId(),
                99L
        )).isInstanceOf(CustomException.class);
    }

    // 이미 REJECTED된 요청을 또 건드릴 때 -> 409 Conflict
    @Test
    void should_fail_when_request_already_handled() {
        Swap swap = swapRepository.save(createSwap(105L, 10L, SwapStatus.OPEN));
        SwapRequest request = swapRequestRepository.save(createRequest(
                swap,
                105L,
                1L,
                2005L,
                20L,
                "A-5",
                "R",
                100000,
                null
        ));
        updateRequestStatus(request.getSwapRequestId(), SwapRequestStatus.REJECTED);

        assertThatThrownBy(() -> swapRequestActionService.cancel(
                swap.getSwapId(),
                request.getSwapRequestId(),
                20L
        )).isInstanceOf(SwapException.class)
                .extracting(ex -> ((SwapException) ex).getErrorCode())
                .isEqualTo(SwapErrorCode.SWAP_REQUEST_ALREADY_HANDLED);
    }

    // 이미 거래가 완료된 글의 요청을 건드릴 때 -> 409 Conflict
    @Test
    void should_fail_when_swap_completed() {
        Swap swap = swapRepository.save(createSwap(106L, 10L, SwapStatus.OPEN));
        SwapRequest request = swapRequestRepository.save(createRequest(
                swap,
                106L,
                1L,
                2006L,
                20L,
                "A-6",
                "R",
                100000,
                null
        ));
        markSwapCompleted(swap.getSwapId());

        assertThatThrownBy(() -> swapRequestActionService.reject(
                swap.getSwapId(),
                request.getSwapRequestId(),
                10L
        )).isInstanceOf(SwapException.class)
                .extracting(ex -> ((SwapException) ex).getErrorCode())
                .isEqualTo(SwapErrorCode.SWAP_ALREADY_COMPLETED);
    }

    private void updateRequestStatus(Long requestId, SwapRequestStatus status) {
        entityManager.createQuery("""
                        update SwapRequest r
                        set r.requestStatus = :status
                        where r.swapRequestId = :requestId
                        """)
                .setParameter("status", status)
                .setParameter("requestId", requestId)
                .executeUpdate();
        entityManager.flush();
        entityManager.clear();
    }

    private void markSwapCompleted(Long swapId) {
        entityManager.createQuery("""
                        update Swap s
                        set s.acceptedRequestId = 9999,
                            s.completedAt = :completedAt
                        where s.swapId = :swapId
                        """)
                .setParameter("completedAt", LocalDateTime.now())
                .setParameter("swapId", swapId)
                .executeUpdate();
        entityManager.flush();
        entityManager.clear();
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
