package com.a406.ddib.ticketing.domain.ticket.docs;

public final class TicketSwapExamples {

    private TicketSwapExamples() {
    }

    public static final String SWAP_REQUEST = """
            {
              "refSwapRequestId": 123,
              "ticketIdA": 1001,
              "ticketIdB": 2001,
              "correlationId": "swap-123-2026-01-26T10:00:00+09:00"
            }
            """;

    public static final String SWAP_RESPONSE_COMPLETED = """
            {
              "status": "COMPLETED",
              "swappedAt": "2026-01-26T10:00:00",
              "reason": null,
              "message": "교환 완료"
            }
            """;

    public static final String SWAP_RESPONSE_REJECTED = """
            {
              "status": "REJECTED",
              "swappedAt": null,
              "reason": "PRICE_MISMATCH",
              "message": "가격 불일치로 교환 불가"
            }
            """;
}
