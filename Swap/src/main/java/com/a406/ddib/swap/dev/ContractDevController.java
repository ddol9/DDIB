package com.a406.ddib.swap.dev;

import com.a406.ddib.swap.domain.swap.client.TicketingClient;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingSwapFailReason;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingSwapRequest;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingSwapResponse;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingSwapResultStatus;
import com.a406.ddib.swap.domain.swap.exception.SwapException;
import com.a406.ddib.swap.domain.swap.service.TicketingErrorMapper;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Profile("local")
@RestController
@RequestMapping("/dev")
public class ContractDevController {

    private final TicketingClient ticketingClient;
    private final TicketingErrorMapper errorMapper;

    public ContractDevController(TicketingClient ticketingClient, TicketingErrorMapper errorMapper) {
        this.ticketingClient = ticketingClient;
        this.errorMapper = errorMapper;
    }

    @GetMapping("/ticketing/swap")
    public ResponseEntity<TicketingSwapResponse> swap() {
        TicketingSwapRequest request = buildRequest();
        TicketingSwapResponse response = ticketingClient.executeSwap(request);
        if (TicketingSwapResultStatus.REJECTED.equals(response.status())) {
            throw new SwapException(errorMapper.map(response.reason()));
        }
        return ResponseEntity.ok(response);
    }

    private TicketingSwapRequest buildRequest() {
        TicketingSwapRequest.Header header = new TicketingSwapRequest.Header(
                "EXECUTE_SWAP_REQUEST",
                "dev-" + OffsetDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                "swap-service"
        );
        TicketingSwapRequest.Participant requester = new TicketingSwapRequest.Participant(
                "USER-A",
                101L,
                120000L
        );
        TicketingSwapRequest.Participant accepter = new TicketingSwapRequest.Participant(
                "USER-B",
                202L,
                120000L
        );
        TicketingSwapRequest.Payload payload = new TicketingSwapRequest.Payload(
                5001L,
                requester,
                accepter
        );
        return new TicketingSwapRequest(header, payload);
    }
}
