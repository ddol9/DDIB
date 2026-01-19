CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    kakao_id VARCHAR(50) NULL,
    nickname VARCHAR(50) NOT NULL,
    user_type ENUM('KAKAO', 'GUEST') NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_kakao_id (kakao_id),
    INDEX idx_user_user_type (user_type)
)
ENGINE=InnoDB
DEFAULT CHARSET = utf8mb4
COLLATE = utf8mb4_unicode_ci;
