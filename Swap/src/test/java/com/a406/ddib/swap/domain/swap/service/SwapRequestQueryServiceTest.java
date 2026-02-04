package com.a406.ddib.swap.domain.swap.service;

import com.a406.ddib.swap.domain.swap.entity.Swap;
import com.a406.ddib.swap.domain.swap.entity.SwapRequest;
import com.a406.ddib.swap.domain.swap.entity.SwapRequestStatus;
import com.a406.ddib.swap.domain.swap.entity.SwapStatus;
import com.a406.ddib.swap.domain.swap.repository.SwapRepository;
import com.a406.ddib.swap.domain.swap.repository.SwapRequestRepository;
import com.a406.ddib.swap.domain.swap.service.dto.SwapReceivedSummaryItem;
import com.a406.ddib.swap.domain.swap.service.dto.SwapRequestListItem;
import jakarta.persistence.EntityManager;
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
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Transactional
class SwapRequestQueryServiceTest {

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

    @Autowired
    private EntityManager entityManager;

    @Test
    void should_return_received_summary_for_owner() {
        Swap ownerSwap = swapRepository.save(createSwap(101L, 10L, SwapStatus.OPEN));
        Swap otherSwap = swapRepository.save(createSwap(202L, 99L, SwapStatus.OPEN));

        swapRequestRepository.save(createRequest(
                ownerSwap,
                101L,
                1L,
                1001L,
                20L,
                DEFAULT_SEAT_LABEL,
                DEFAULT_SEAT_TYPE,
                DEFAULT_SEAT_PRICE,
                null
        ));
        swapRequestRepository.save(createRequest(
                otherSwap,
                202L,
                1L,
                2002L,
                30L,
                "B-1",
                "S",
                110000,
                null
        ));

        List<SwapReceivedSummaryItem> summary = swapRequestService.getReceivedSummary(10L);

        assertThat(summary).hasSize(1);
        assertThat(summary.get(0).swapId()).isEqualTo(ownerSwap.getSwapId());
        assertThat(summary.get(0).pendingCount()).isEqualTo(1);
    }

    @Test
    void should_return_received_summary_only_pending() {
        Swap ownerSwap = swapRepository.save(createSwap(103L, 10L, SwapStatus.OPEN));

        SwapRequest pending = swapRequestRepository.save(createRequest(
                ownerSwap,
                103L,
                1L,
                1003L,
                20L,
                "A-2",
                "R",
                100000,
                null
        ));
        SwapRequest rejected = swapRequestRepository.save(createRequest(
                ownerSwap,
                103L,
                1L,
                1004L,
                21L,
                "A-3",
                "R",
                100000,
                null
        ));
        updateRequestStatus(rejected.getSwapRequestId(), SwapRequestStatus.REJECTED);

        List<SwapReceivedSummaryItem> summary = swapRequestService.getReceivedSummary(10L);

        assertThat(summary).hasSize(1);
        assertThat(summary.get(0).pendingCount()).isEqualTo(1);
        assertThat(summary.get(0).hasPending()).isTrue();
        assertThat(pending.getSwapRequestId()).isNotNull();
    }

    @Test
    void should_return_sent_requests_for_owner() {
        Swap targetSwap = swapRepository.save(createSwap(104L, 10L, SwapStatus.OPEN));
        Swap otherSwap = swapRepository.save(createSwap(105L, 11L, SwapStatus.OPEN));

        SwapRequest sent = swapRequestRepository.save(createRequest(
                targetSwap,
                104L,
                1L,
                5001L,
                30L,
                "C-1",
                "S",
                120000,
                "offer"
        ));
        swapRequestRepository.save(createRequest(
                otherSwap,
                105L,
                1L,
                5002L,
                31L,
                "C-2",
                "S",
                120000,
                "offer"
        ));

        List<SwapRequestListItem> list = swapRequestService.getSent(30L);

        assertThat(list).hasSize(1);
        assertThat(list.get(0).requestId()).isEqualTo(sent.getSwapRequestId());
        assertThat(list.get(0).offerUserId()).isEqualTo(30L);
    }

    @Test
    void should_not_include_canceled_in_sent_list() {
        Swap targetSwap = swapRepository.save(createSwap(106L, 10L, SwapStatus.OPEN));

        SwapRequest canceled = swapRequestRepository.save(createRequest(
                targetSwap,
                106L,
                1L,
                6001L,
                40L,
                "D-1",
                "A",
                90000,
                null
        ));
        updateRequestStatus(canceled.getSwapRequestId(), SwapRequestStatus.CANCELED);

        List<SwapRequestListItem> list = swapRequestService.getSent(40L);

        assertThat(list).isEmpty();
    }

    @Test
    void should_return_received_detail_for_swap() {
        Swap ownerSwap = swapRepository.save(createSwap(107L, 10L, SwapStatus.OPEN));
        SwapRequest first = swapRequestRepository.save(createRequest(
                ownerSwap,
                107L,
                1L,
                7001L,
                50L,
                "E-1",
                "R",
                130000,
                "message"
        ));
        swapRequestRepository.save(createRequest(
                ownerSwap,
                107L,
                1L,
                7002L,
                51L,
                "E-2",
                "R",
                130000,
                null
        ));

        List<SwapRequestListItem> detail = swapRequestService.getReceivedDetail(10L, ownerSwap.getSwapId());

        assertThat(detail).hasSize(2);
        assertThat(detail.get(0).swapId()).isEqualTo(ownerSwap.getSwapId());
        assertThat(detail)
                .extracting(SwapRequestListItem::requestId)
                .contains(first.getSwapRequestId());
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
