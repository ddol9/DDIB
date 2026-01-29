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

    /**
     * 토큰 무효화 (대기열 서버가 관리하므로 RealTime에서는 로그만 남김)
     * 실제 토큰 삭제는 대기열 서버에서 처리해야 함
     */
    public void invalidateToken(Long performanceId, Long optionId, String tokenId) {
        log.info("Token invalidate requested (managed by queue server): performanceId={}, optionId={}, tokenId={}",
                 performanceId, optionId, tokenId);
    }
}
