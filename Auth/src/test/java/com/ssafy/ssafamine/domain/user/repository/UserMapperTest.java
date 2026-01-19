package com.ssafy.ssafamine.domain.user.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import com.a406.ddib.domain.user.repository.UserMapper;
import com.a406.ddib.domain.user.repository.dto.UserInsertCommand;
import com.a406.ddib.domain.user.vo.UserType;
import com.a406.ddib.domain.user.vo.UserVO;
import com.a406.ddib.global.config.MyBatisConfig;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@MybatisTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:testdb;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_UPPER=false;NON_KEYWORDS=USER",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.flyway.enabled=false",
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false"
})
@Import(MyBatisConfig.class)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class UserMapperTest {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        jdbcTemplate.execute("DROP TABLE IF EXISTS users");
        jdbcTemplate.execute("""
                CREATE TABLE users (
                    id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    kakao_id VARCHAR(50),
                    nickname VARCHAR(50) NOT NULL,
                    user_type VARCHAR(10) NOT NULL,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                )
                """);
    }

    @Test
    void should_insert_and_find_guest_user() {
        UserInsertCommand command = UserInsertCommand.builder()
                .kakaoId(null)
                .nickname("guest-user")
                .userType(UserType.GUEST)
                .build();

        userMapper.insertUser(command);
        Long userId = userMapper.getLastInsertId();
        Optional<UserVO> result = userMapper.findById(userId);

        assertThat(result).isPresent();
        assertThat(result.get().getNickname()).isEqualTo("guest-user");
        assertThat(result.get().getUserType()).isEqualTo(UserType.GUEST);
    }

    @Test
    void should_find_by_kakao_id() {
        UserInsertCommand command = UserInsertCommand.builder()
                .kakaoId("kakao-123")
                .nickname("kakao-user")
                .userType(UserType.KAKAO)
                .build();

        userMapper.insertUser(command);
        Long userId = userMapper.getLastInsertId();
        Optional<UserVO> result = userMapper.findByKakaoId("kakao-123");

        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(userId);
        assertThat(result.get().getUserType()).isEqualTo(UserType.KAKAO);
    }
}
