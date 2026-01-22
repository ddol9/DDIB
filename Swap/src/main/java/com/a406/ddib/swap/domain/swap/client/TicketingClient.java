package com.a406.ddib.swap.domain.swap.client;

import com.a406.ddib.swap.domain.swap.client.dto.TicketingSwapRequest;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingSwapResponse;

// Swap 서비스가 Ticketing 서비스에게 “교환 실행해줘” 라고 요청할 때 호출할 추상화 인터페이스
public interface TicketingClient {
    TicketingSwapResponse executeSwap(TicketingSwapRequest request);
}
