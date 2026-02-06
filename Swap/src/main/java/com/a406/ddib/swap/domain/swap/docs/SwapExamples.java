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

    public static final String TOGGLE_STATUS_RESPONSE = """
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
              "message": "교환 요청드립니다."
            }
            """;

    public static final String CREATE_RESPONSE = """
            {
              "swapId": 1,
              "swapRequestId": 10,
              "requestStatus": "PENDING"
            }
            """;

    public static final String RECEIVED_SUMMARY = """
            [
              {
                "swapId": 1,
                "targetTicketId": 1001,
                "pendingCount": 2,
                "hasPending": true
              }
            ]
            """;

    public static final String RECEIVED_DETAIL = """
            [
              {
                "swapId": 1,
                "performanceId": 3001,
                "targetTicketId": 1001,
                "targetSeatLabel": "A-1",
                "targetSeatNumber": 1,
                "targetSeatType": "R",
                "targetSeatPrice": 120000,
                "swapStatus": "OPEN",
                "swapCreatedAt": "2026-01-23T10:00:00",
                "completedAt": null,
                "requestId": 10,
                "offerTicketId": 2001,
                "offerUserId": 20,
                "offerSeatLabel": "B-1",
                "offerSeatNumber": 1,
                "offerSeatType": "S",
                "offerSeatPrice": 110000,
                "requestStatus": "PENDING",
                "offerMessage": "교환 요청드립니다."
              }
            ]
            """;

    public static final String SENT_LIST = """
            [
              {
                "swapId": 1,
                "performanceId": 3001,
                "targetTicketId": 1001,
                "targetSeatLabel": "A-1",
                "targetSeatNumber": 1,
                "targetSeatType": "R",
                "targetSeatPrice": 120000,
                "swapStatus": "OPEN",
                "swapCreatedAt": "2026-01-23T10:00:00",
                "completedAt": null,
                "requestId": 10,
                "offerTicketId": 2001,
                "offerUserId": 20,
                "offerSeatLabel": "B-1",
                "offerSeatNumber": 1,
                "offerSeatType": "S",
                "offerSeatPrice": 110000,
                "requestStatus": "PENDING",
                "offerMessage": "교환 요청드립니다."
              }
            ]
            """;

    public static final String NOTICE_RESPONSE = """
            {
              "items": [
                {
                  "type": "SWAP_REQUEST_RECEIVED",
                  "eventAt": "2026-01-23T10:30:00",
                  "sourceId": 10,
                  "swapId": 1,
                  "requestId": 10,
                  "targetTicketId": 1001,
                  "offerTicketId": 2001,
                  "counterpartUserId": 20,
                  "performanceId": 3001,
                  "targetSeatLabel": "A-1",
                  "targetSeatType": "R",
                  "targetSeatPrice": 120000,
                  "offerSeatLabel": "B-1",
                  "offerSeatType": "S",
                  "offerSeatPrice": 110000
                }
              ],
              "nextCursor": "2026-01-23T10:30:00|SWAP_REQUEST_RECEIVED|10",
              "hasNext": false
            }
            """;

    public static final String ACTION_REQUEST = """
            {
              "requestId": 10
            }
            """;

    public static final String ACTION_ACCEPT_RESPONSE = """
            {
              "requestId": 10,
              "requestStatus": "ACCEPTED"
            }
            """;

    public static final String ACTION_REJECT_RESPONSE = """
            {
              "requestId": 10,
              "requestStatus": "REJECTED"
            }
            """;

    public static final String ACTION_CANCEL_RESPONSE = """
            {
              "requestId": 10,
              "requestStatus": "CANCELED"
            }
            """;

    public static final String SEAT_STATUS_RESPONSE = """
            {
              "swapId": 1,
              "performanceId": 3001,
              "performanceOptionId": 4001,
              "myTicketId": 1001,
              "mySeat": {
                "seatId": 501,
                "seatLabel": "A",
                "seatNumber": 5,
                "seatType": "VIP",
                "price": 120000
              },
              "seats": [
                {
                  "seatId": 501,
                  "seatLabel": "A",
                  "seatNumber": 5,
                  "seatType": "VIP",
                  "price": 120000,
                  "status": "ME"
                },
                {
                  "seatId": 502,
                  "seatLabel": "A",
                  "seatNumber": 6,
                  "seatType": "VIP",
                  "price": 120000,
                  "status": "AVAILABLE"
                }
              ]
            }
            """;
}