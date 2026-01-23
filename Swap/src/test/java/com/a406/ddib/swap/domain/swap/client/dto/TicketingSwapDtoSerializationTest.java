package com.a406.ddib.swap.domain.swap.client.dto;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TicketingSwapDtoSerializationTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void should_serialize_ticketing_swap_request_with_contract_fields() throws Exception {
        TicketingSwapRequest.Header header = new TicketingSwapRequest.Header(
                "EXECUTE_SWAP_REQUEST",
                "corr-1234",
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
        TicketingSwapRequest request = new TicketingSwapRequest(header, payload);

        String json = objectMapper.writeValueAsString(request);
        JsonNode actual = objectMapper.readTree(json);
        JsonNode expected = objectMapper.readTree("""
                {
                  "header": {
                    "eventType": "EXECUTE_SWAP_REQUEST",
                    "correlationId": "corr-1234",
                    "source": "swap-service"
                  },
                  "payload": {
                    "tradeId": 5001,
                    "requester": {
                      "userId": "USER-A",
                      "ticketId": 101,
                      "price": 120000
                    },
                    "accepter": {
                      "userId": "USER-B",
                      "ticketId": 202,
                      "price": 120000
                    }
                  }
                }
                """);

        assertThat(actual).isEqualTo(expected);
    }

    @Test
    void should_serialize_ticketing_swap_response_success() throws Exception {
        TicketingSwapResponse response = TicketingSwapResponse.success("2026-01-22T12:00:00+09:00");

        String json = objectMapper.writeValueAsString(response);
        JsonNode actual = objectMapper.readTree(json);
        JsonNode expected = objectMapper.readTree("""
                {
                  "status": "COMPLETED",
                  "swappedAt": "2026-01-22T12:00:00+09:00",
                  "reason": null
                }
                """);

        assertThat(actual).isEqualTo(expected);
    }

    @Test
    void should_serialize_ticketing_swap_response_failure() throws Exception {
        TicketingSwapResponse response = TicketingSwapResponse.failure(TicketingSwapFailReason.PRICE_MISMATCH);

        String json = objectMapper.writeValueAsString(response);
        JsonNode actual = objectMapper.readTree(json);
        JsonNode expected = objectMapper.readTree("""
                {
                  "status": "REJECTED",
                  "swappedAt": null,
                  "reason": "PRICE_MISMATCH"
                }
                """);

        assertThat(actual).isEqualTo(expected);
    }
}
