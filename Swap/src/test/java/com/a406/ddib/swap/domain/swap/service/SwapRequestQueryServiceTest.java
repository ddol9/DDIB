package com.a406.ddib.swap.domain.swap.service;

import com.a406.ddib.swap.domain.swap.entity.Swap;
import com.a406.ddib.swap.domain.swap.entity.SwapRequest;
import com.a406.ddib.swap.domain.swap.entity.SwapRequestStatus;
import com.a406.ddib.swap.domain.swap.entity.SwapStatus;
import com.a406.ddib.swap.domain.swap.repository.SwapRepository;
import com.a406.ddib.swap.domain.swap.repository.SwapRequestRepository;
import com.a406.ddib.swap.domain.swap.service.dto.SwapRequestListItem;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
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

    @Autowired
    private SwapRequestService swapRequestService;

    @Autowired
    private SwapRepository swapRepository;

    @Autowired
    private SwapRequestRepository swapRequestRepository;

    @Test
    void should_return_received_requests_for_owner() {
        Swap ownerSwap = swapRepository.save(Swap.create(101L, 10L, SwapStatus.OPEN));
        Swap otherSwap = swapRepository.save(Swap.create(202L, 99L, SwapStatus.OPEN));

        SwapRequest first = swapRequestRepository.save(SwapRequest.create(
                ownerSwap,
                101L,
                1L,
                1001L,
                20L,
                "A-1",
                "R",
                100000,
                null
        ));
        swapRequestRepository.save(SwapRequest.create(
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

        Page<SwapRequestListItem> page = swapRequestService.getReceived(10L, 0, 20);
        List<SwapRequestListItem> content = page.getContent();

        assertThat(content).hasSize(1);
        assertThat(content.get(0).swapId()).isEqualTo(ownerSwap.getSwapId());
        assertThat(content.get(0).requestId()).isEqualTo(first.getSwapRequestId());
    }

    @Test
    void should_return_received_sorted_by_request_id_desc() {
        Swap ownerSwap = swapRepository.save(Swap.create(103L, 10L, SwapStatus.OPEN));

        SwapRequest older = swapRequestRepository.save(SwapRequest.create(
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
        SwapRequest newer = swapRequestRepository.save(SwapRequest.create(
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

        Page<SwapRequestListItem> page = swapRequestService.getReceived(10L, 0, 20);
        List<SwapRequestListItem> content = page.getContent();

        assertThat(content).hasSize(2);
        assertThat(content.get(0).requestId()).isEqualTo(newer.getSwapRequestId());
        assertThat(content.get(1).requestId()).isEqualTo(older.getSwapRequestId());
    }

    @Test
    void should_return_sent_requests_for_owner() {
        Swap targetSwap = swapRepository.save(Swap.create(104L, 10L, SwapStatus.OPEN));
        Swap otherSwap = swapRepository.save(Swap.create(105L, 11L, SwapStatus.OPEN));

        SwapRequest sent = swapRequestRepository.save(SwapRequest.create(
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
        swapRequestRepository.save(SwapRequest.create(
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

        Page<SwapRequestListItem> page = swapRequestService.getSent(30L, 0, 20);
        List<SwapRequestListItem> content = page.getContent();

        assertThat(content).hasSize(1);
        assertThat(content.get(0).requestId()).isEqualTo(sent.getSwapRequestId());
        assertThat(content.get(0).offerUserId()).isEqualTo(30L);
    }

    @Test
    void should_return_sent_sorted_by_request_id_desc() {
        Swap targetSwap = swapRepository.save(Swap.create(106L, 10L, SwapStatus.OPEN));

        SwapRequest older = swapRequestRepository.save(SwapRequest.create(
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
        SwapRequest newer = swapRequestRepository.save(SwapRequest.create(
                targetSwap,
                106L,
                1L,
                6002L,
                40L,
                "D-2",
                "A",
                90000,
                null
        ));

        Page<SwapRequestListItem> page = swapRequestService.getSent(40L, 0, 20);
        List<SwapRequestListItem> content = page.getContent();

        assertThat(content).hasSize(2);
        assertThat(content.get(0).requestId()).isEqualTo(newer.getSwapRequestId());
        assertThat(content.get(1).requestId()).isEqualTo(older.getSwapRequestId());
    }
}
