package com.a406.ddib.swap.domain.swap.docs;

public final class SwapExamples {

    private SwapExamples() {
    }

    public static final String TOGGLE_RESPONSE = """
            {
              "swapId": 1,
              "ticketId": 1001,
              "status": "OPEN"
            }
            """;

    public static final String CREATE_REQUEST = """
            {
              "targetTicketId": 1001,
              "offerTicketId": 2001,
              "message": "교환 요청합니다."
            }
            """;

    public static final String CREATE_RESPONSE = """
            {
              "swapId": 1,
              "swapRequestId": 10,
              "requestStatus": "PENDING"
            }
            """;

    public static final String LIST_ITEM = """
            {
              "content": [
                {
                  "swapId": 1,
                  "performanceId": 3001,
                  "targetTicketId": 1001,
                  "targetSeatLabel": "A-1",
                  "targetSeatType": "R",
                  "targetSeatPrice": 120000,
                  "swapStatus": "OPEN",
                  "swapCreatedAt": "2026-01-23T10:00:00",
                  "completedAt": null,
                  "requestId": 10,
                  "offerTicketId": 2001,
                  "offerUserId": 20,
                  "offerSeatLabel": "B-1",
                  "offerSeatType": "S",
                  "offerSeatPrice": 110000,
                  "requestStatus": "PENDING",
                  "offerMessage": "교환 요청합니다."
                }
              ],
              "page": 0,
              "size": 20,
              "totalElements": 1,
              "totalPages": 1,
              "first": true,
              "last": true
            }
            """;
}
