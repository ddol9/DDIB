package com.a406.ddib.auth.domain.auth.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.a406.ddib.auth.domain.auth.dto.LoginResponse;
import com.a406.ddib.auth.domain.auth.dto.UserResponse;
import com.a406.ddib.auth.domain.auth.entity.Credential;
import com.a406.ddib.auth.domain.auth.entity.User;
import com.a406.ddib.auth.domain.auth.exception.UserErrorCode;
import com.a406.ddib.auth.domain.auth.repository.CredentialRepository;
import com.a406.ddib.auth.domain.auth.repository.UserRepository;
import com.a406.ddib.auth.global.config.properties.JwtProperties;
import com.a406.ddib.auth.global.enums.Role;
import com.a406.ddib.auth.global.exception.CustomException;
import com.a406.ddib.auth.global.jwt.JwtTokenPair;
import com.a406.ddib.auth.global.jwt.JwtTokenProvider;
import com.a406.ddib.auth.global.model.UserVO;
import com.a406.ddib.auth.global.token.TokenStore;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthTestService {

    private final UserRepository userRepository;
    private final CredentialRepository credentialRepository;
    private final JwtTokenProvider jwtTokenProvider;
    private final TokenStore tokenStore;
    private final JwtProperties jwtProperties;

    @Transactional
    public List<Long> createDummyUsers() {
        List<Long> createdUserIds = new ArrayList<>();
        long startIndex = userRepository.findTopByOrderByUserIdDesc()
                .map(User::getUserId)
                .orElse(0L) + 1L;

        for (long i = startIndex; i < startIndex + 10; i++) {
            String phoneNumber = String.format("010-0000-%04d", i);
            String providerUid = "test_uid_" + i;

            // 이미 존재하는지 확인 (Optional)
            Optional<Credential> existingCredential = credentialRepository.findByProviderAndProviderUid("TEST", providerUid);
            if (existingCredential.isPresent()) {
                log.info("Dummy user {} already exists.", i);
                createdUserIds.add(existingCredential.get().getUser().getUserId());
                continue;
            }

            User user = User.builder()
                    .name("Dummy User " + i)
                    .phoneNumber(phoneNumber)
                    .role(Role.USER)
                    .build();

            User savedUser = userRepository.save(user);
            createdUserIds.add(savedUser.getUserId());

            Credential credential = Credential.builder()
                    .user(savedUser)
                    .provider("TEST")
                    .providerUid(providerUid)
                    .build();

            credentialRepository.save(credential);
        }
        return createdUserIds;
    }

    @Transactional
    public LoginResponse loginTestUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new CustomException(UserErrorCode.USER_NOT_FOUND));

        UserVO userVO = UserVO.from(user);
        JwtTokenPair tokenPair = jwtTokenProvider.generateTokenPair(userVO.getUserId(), userVO.getName(), userVO.getRole());
        tokenStore.saveRefreshToken(userVO.getUserId(), tokenPair.refreshToken(), jwtProperties.refreshTokenValiditySeconds());

        return LoginResponse.of(tokenPair.accessToken(), tokenPair.refreshToken(), UserResponse.from(userVO));
    }
}
