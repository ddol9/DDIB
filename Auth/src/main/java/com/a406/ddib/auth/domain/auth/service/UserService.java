package com.a406.ddib.auth.domain.auth.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.a406.ddib.auth.domain.auth.entity.User;
import com.a406.ddib.auth.domain.auth.repository.UserRepository;
import com.a406.ddib.auth.domain.auth.exception.UserErrorCode;
import com.a406.ddib.auth.global.exception.CustomException;
import com.a406.ddib.auth.global.model.UserVO;

import lombok.RequiredArgsConstructor;


@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;

    public UserVO getByUserId(Long userId) {
        return userRepository.findById(userId)
                .map(UserVO::from)
                .orElseThrow(() -> new CustomException(UserErrorCode.USER_NOT_FOUND));
    }

    /** 회원정보 수정 */
    @Transactional
    public UserVO updateUser(Long userId, String nickname) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new CustomException(UserErrorCode.USER_NOT_FOUND));

        // 엔티티의 더티 체킹(Dirty Checking) 활용
        user.updateName(nickname);
        return UserVO.from(user);
    }

    /** 회원 탈퇴 */
    @Transactional
    public void deleteUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new CustomException(UserErrorCode.USER_NOT_FOUND));
        userRepository.delete(user);
    }
}
