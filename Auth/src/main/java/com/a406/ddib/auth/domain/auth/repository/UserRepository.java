package com.a406.ddib.auth.domain.auth.repository;

import com.a406.ddib.auth.domain.auth.entity.User;
import com.a406.ddib.auth.global.model.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, String> {

    default Optional<UserVO> findByUserId(String userId) {
        return findById(userId).map(UserVO::from);
    }

    default UserVO saveUser(User user) {
        return UserVO.from(save(user));
    }
}