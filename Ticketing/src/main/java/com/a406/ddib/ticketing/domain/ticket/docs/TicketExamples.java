package com.a406.ddib.ticketing.domain.ticket.docs;

public final class TicketExamples {

    private TicketExamples() {
    }

    public static final String MY_TICKET_LIST_RESPONSE = "{\n"
            + "  \"content\": [\n"
            + "    {\n"
            + "      \"ticketId\": 10,\n"
            + "      \"status\": \"ISSUED\",\n"
            + "      \"price\": 120000,\n"
            + "      \"seatId\": 1001,\n"
            + "      \"seatLabel\": \"A\",\n"
            + "      \"seatNumber\": 1,\n"
            + "      \"performanceId\": 50,\n"
            + "      \"optionId\": 300,\n"
            + "      \"performanceTitle\": \"뮤지컬 AAA\",\n"
            + "      \"optionStartAt\": \"2026-02-10T19:00:00\",\n"
            + "      \"issuedAt\": \"2026-01-31T10:00:00\"\n"
            + "    }\n"
            + "  ],\n"
            + "  \"pageable\": {\n"
            + "    \"pageNumber\": 0,\n"
            + "    \"pageSize\": 20\n"
            + "  },\n"
            + "  \"totalElements\": 1,\n"
            + "  \"totalPages\": 1,\n"
            + "  \"size\": 20,\n"
            + "  \"number\": 0,\n"
            + "  \"first\": true,\n"
            + "  \"last\": true,\n"
            + "  \"numberOfElements\": 1,\n"
            + "  \"empty\": false\n"
            + "}";

    public static final String MY_TICKET_DETAIL_RESPONSE = "{\n"
            + "  \"ticketId\": 10,\n"
            + "  \"status\": \"ISSUED\",\n"
            + "  \"issuedAt\": \"2026-01-31T10:00:00\",\n"
            + "  \"price\": 120000,\n"
            + "  \"paymentId\": 5001,\n"
            + "  \"seatId\": 1001,\n"
            + "  \"seatLabel\": \"A\",\n"
            + "  \"seatNumber\": 1,\n"
            + "  \"seatType\": \"VIP\",\n"
            + "  \"performanceId\": 50,\n"
            + "  \"performanceTitle\": \"뮤지컬 AAA\",\n"
            + "  \"performanceStartDate\": \"2026-02-01\",\n"
            + "  \"performanceEndDate\": \"2026-02-28\",\n"
            + "  \"optionId\": 300,\n"
            + "  \"optionStartAt\": \"2026-02-10T19:00:00\",\n"
            + "  \"venueName\": \"A 공연장\",\n"
            + "  \"venueAddress\": \"서울시 어딘가 123\"\n"
            + "}";

    public static final String ERROR_UNAUTHORIZED = "{\n"
            + "  \"timestamp\": \"2026-01-31T10:00:00\",\n"
            + "  \"statusCode\": 401,\n"
            + "  \"errorCode\": \"C1002\",\n"
            + "  \"message\": \"인증 필요\",\n"
            + "  \"path\": \"/api/ticketing/tickets/me\"\n"
            + "}";

    public static final String ERROR_NOT_FOUND = "{\n"
            + "  \"timestamp\": \"2026-01-31T10:00:00\",\n"
            + "  \"statusCode\": 404,\n"
            + "  \"errorCode\": \"T1001\",\n"
            + "  \"message\": \"티켓을 찾을 수 없습니다.\",\n"
            + "  \"path\": \"/api/ticketing/tickets/me/10\"\n"
            + "}";
}
