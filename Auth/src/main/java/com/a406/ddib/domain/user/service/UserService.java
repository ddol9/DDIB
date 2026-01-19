package com.a406.ddib.domain.user.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.a406.ddib.domain.user.exception.UserErrorCode;
import com.a406.ddib.domain.user.repository.UserMapper;
import com.a406.ddib.domain.user.repository.dto.UserInsertCommand;
import com.a406.ddib.domain.user.vo.UserType;
import com.a406.ddib.domain.user.vo.UserVO;
import com.a406.ddib.global.exception.CommonErrorCode;
import com.a406.ddib.global.exception.CustomException;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserMapper userMapper;

    public UserVO getById(Long id) {
        return userMapper.findById(id)
                .orElseThrow(() -> new CustomException(UserErrorCode.USER_NOT_FOUND));
    }

    public Optional<UserVO> findByKakaoId(String kakaoId) {
        if (kakaoId == null) {
            return Optional.empty();
        }
        return userMapper.findByKakaoId(kakaoId);
    }

    @Transactional
    public UserVO createKakaoUser(String kakaoId, String nickname) {
        UserInsertCommand command = UserInsertCommand.builder()
                .kakaoId(kakaoId)
                .nickname(nickname)
                .userType(UserType.KAKAO)
                .build();
        userMapper.insertUser(command);
        Long userId = userMapper.getLastInsertId();
        return userMapper.findById(userId)
                .orElseThrow(() -> new CustomException(CommonErrorCode.INTERNAL_SERVER_ERROR));
    }

    @Transactional
    public UserVO createGuestUser(String nickname) {
        UserInsertCommand command = UserInsertCommand.builder()
                .nickname(nickname)
                .userType(UserType.GUEST)
                .build();
        userMapper.insertUser(command);
        Long userId = userMapper.getLastInsertId();
        return userMapper.findById(userId)
                .orElseThrow(() -> new CustomException(CommonErrorCode.INTERNAL_SERVER_ERROR));
    }
}
