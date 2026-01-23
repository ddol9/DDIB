package com.a406.ddib.realtime.domain.seat.service;

import com.a406.ddib.realtime.domain.seat.dto.TokenInfo;
import com.a406.ddib.realtime.domain.seat.repository.SeatRedisRepository;
import com.a406.ddib.realtime.global.exception.CustomException;
import com.a406.ddib.realtime.global.exception.SeatErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class TokenValidationService {

    private final SeatRedisRepository seatRedisRepository;

    public TokenInfo validateToken(String tokenId) {
        Optional<TokenInfo> tokenInfoOpt = seatRedisRepository.findToken(tokenId);

        if (tokenInfoOpt.isEmpty()) {
            log.warn("Token not found: {}", tokenId);
            throw new CustomException(SeatErrorCode.TOKEN_NOT_FOUND);
        }

        TokenInfo tokenInfo = tokenInfoOpt.get();

        if (tokenInfo.isExpired()) {
            log.warn("Token expired: {}", tokenId);
            seatRedisRepository.deleteToken(tokenId);
            throw new CustomException(SeatErrorCode.TOKEN_EXPIRED);
        }

        return tokenInfo;
    }

    public Optional<TokenInfo> findToken(String tokenId) {
        return seatRedisRepository.findToken(tokenId);
    }

    public void invalidateToken(String tokenId) {
        seatRedisRepository.deleteToken(tokenId);
        log.info("Token invalidated: {}", tokenId);
    }
}
