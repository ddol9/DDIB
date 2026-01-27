package com.a406.ddib.realtime.domain.seat.service;

import com.a406.ddib.realtime.domain.seat.dto.TokenInfo;
import com.a406.ddib.realtime.domain.seat.repository.SeatStore;
import com.a406.ddib.realtime.global.exception.CustomException;
import com.a406.ddib.realtime.domain.seat.exception.SeatErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class TokenValidationService {

    private final SeatStore seatStore;

    public TokenInfo validateToken(Long performanceId, Long optionId, String tokenId) {
        Optional<TokenInfo> tokenInfoOpt = seatStore.findToken(performanceId, optionId, tokenId);

        if (tokenInfoOpt.isEmpty()) {
            log.warn("Token not found or expired: performanceId={}, optionId={}, tokenId={}",
                     performanceId, optionId, tokenId);
            throw new CustomException(SeatErrorCode.TOKEN_NOT_FOUND);
        }

        return tokenInfoOpt.get();
    }

    public Optional<TokenInfo> findToken(Long performanceId, Long optionId, String tokenId) {
        return seatStore.findToken(performanceId, optionId, tokenId);
    }

    public void invalidateToken(Long performanceId, Long optionId, String tokenId) {
        seatStore.deleteToken(performanceId, optionId, tokenId);
        log.info("Token invalidated: performanceId={}, optionId={}, tokenId={}",
                 performanceId, optionId, tokenId);
    }
}
