package com.a406.ddib.domain.user.repository;

import com.a406.ddib.domain.user.repository.dto.UserInsertCommand;
import com.a406.ddib.domain.user.vo.UserVO;

import java.util.Optional;

public interface UserMapper {

    Optional<UserVO> findById(Long id);

    Optional<UserVO> findByKakaoId(String kakaoId);

    Optional<UserVO> findByNickname(String nickname);

    void insertUser(UserInsertCommand command);

    Long getLastInsertId();
}
