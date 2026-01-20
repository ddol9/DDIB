package com.a406.ddib.auth.domain.auth.service;

import com.a406.ddib.auth.domain.auth.entity.Credential;
import com.a406.ddib.auth.domain.auth.entity.User;
import com.a406.ddib.auth.domain.auth.repository.CredentialRepository;
import com.a406.ddib.auth.domain.auth.repository.UserRepository;
import com.a406.ddib.auth.global.enums.Role;
import com.a406.ddib.auth.global.exception.CustomException;
import com.a406.ddib.auth.global.exception.ErrorCode;
import com.a406.ddib.auth.global.model.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final CredentialRepository credentialRepository;

    @Transactional
    public UserVO getOrCreateUser(String provider, String providerUid, String name, String email) {
        return credentialRepository.findByProviderAndProviderUid(provider, providerUid)
                .map(credential -> UserVO.from(credential.getUser()))
                .orElseGet(() -> UserVO.from(createNewUser(provider, providerUid, name, email)));
    }

    @Transactional
    public User createNewUser(String provider, String providerUid, String nickname, String email) {
        // 1. User 엔티티 생성 (ID는 UUID 등을 활용하여 생성)
        User user = User.builder()
                .userId(UUID.randomUUID().toString())
                .email(email)
                .name(nickname)
                .role(Role.USER)
                .build();

        User savedUser = userRepository.save(user);

        // 2. Credential 엔티티 생성 및 연관관계 설정
        Credential credential = Credential.builder()
                .user(savedUser)
                .provider(provider)
                .providerUid(providerUid)
                .build();

        credentialRepository.save(credential);

        return savedUser;
    }

    public UserVO getByUserId(String userId) {
        return userRepository.findById(userId)
                .map(UserVO::from)
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));
    }

    /** 회원정보 수정 */
    @Transactional
    public UserVO updateUser(String userId, String nickname) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

        // 엔티티의 더티 체킹(Dirty Checking) 활용
        user.updateName(nickname);
        return UserVO.from(user);
    }

    /** 회원 탈퇴 */
    @Transactional
    public void deleteUser(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));
        userRepository.delete(user);
    }
}
