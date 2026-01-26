package com.a406.ddib.swap.domain.swap.service;

import com.a406.ddib.swap.domain.swap.entity.Swap;
import com.a406.ddib.swap.domain.swap.entity.SwapRequest;
import com.a406.ddib.swap.domain.swap.entity.SwapRequestStatus;
import com.a406.ddib.swap.domain.swap.entity.SwapStatus;
import com.a406.ddib.swap.domain.swap.exception.SwapErrorCode;
import com.a406.ddib.swap.domain.swap.exception.SwapException;
import com.a406.ddib.swap.domain.swap.repository.SwapRepository;
import com.a406.ddib.swap.domain.swap.repository.SwapRequestRepository;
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
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "TICKETING_MOCK_MODE=PRICE_MISMATCH"
})
@Transactional
class SwapRequestAcceptServiceFailureTest {

    @Autowired
    private SwapRequestActionService swapRequestActionService;

    @Autowired
    private SwapRepository swapRepository;

    @Autowired
    private SwapRequestRepository swapRequestRepository;

    @Test
    void should_not_update_when_ticketing_fails() {
        Swap swap = swapRepository.save(Swap.create(301L, 10L, SwapStatus.OPEN));
        SwapRequest request = swapRequestRepository.save(SwapRequest.create(
                swap,
                301L,
                1L,
                4001L,
                20L,
                "B-1",
                "S",
                110000,
                null
        ));

        assertThatThrownBy(() -> swapRequestActionService.accept(
                swap.getSwapId(),
                request.getSwapRequestId(),
                10L
        )).isInstanceOf(SwapException.class)
                .extracting(ex -> ((SwapException) ex).getErrorCode())
                .isEqualTo(SwapErrorCode.TICKETING_PRICE_MISMATCH);

        Swap reloaded = swapRepository.findById(swap.getSwapId()).orElseThrow();
        SwapRequest reloadedRequest = swapRequestRepository.findById(request.getSwapRequestId()).orElseThrow();
        assertThat(reloaded.getAcceptedRequestId()).isNull();
        assertThat(reloaded.getCompletedAt()).isNull();
        assertThat(reloadedRequest.getRequestStatus()).isEqualTo(SwapRequestStatus.PENDING);
    }
}
