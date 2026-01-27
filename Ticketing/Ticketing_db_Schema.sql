DROP DATABASE IF EXISTS ticketing_db;

-- 데이터베이스 생성 및 선택
CREATE DATABASE IF NOT EXISTS ticketing_db;

use ticketing_db;

-- Ticketing System Database Schema (MySQL)

-- 데이터베이스 생성 및 선택
CREATE DATABASE IF NOT EXISTS ticketing;
USE ticketing;

-- 1. 장소 테이블 (Venue)
-- 공연이 진행되는 물리적인 장소 정보를 저장합니다.
CREATE TABLE `venue` (
  `venue_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '장소 ID',
  `name` VARCHAR(255) NOT NULL COMMENT '장소명',
  `address` VARCHAR(500) COMMENT '주소',
  `capacity` INT COMMENT '수용 인원',
  `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '생성일',
  PRIMARY KEY (`venue_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. 공연 테이블 (Performance)
-- 공연의 기본 정보 및 예매 제한 사항을 관리합니다.
CREATE TABLE `performance` (
  `performance_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '공연 ID',
  `venue_id` BIGINT NOT NULL COMMENT '장소 ID',
  `category` VARCHAR(50) COMMENT '카테고리 (뮤지컬, 콘서트 등)',
  `title` VARCHAR(255) NOT NULL COMMENT '공연명',
  `description` TEXT COMMENT '상세 설명',
  `start_date` DATE COMMENT '공연 시작일',
  `end_date` DATE COMMENT '공연 종료일',
  `max_tickets_per_user` INT DEFAULT 4 COMMENT '인당 예매 한도',
  `performance_img` VARCHAR(500) COMMENT '공연 대표 이미지 URL',
  `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '생성일',
  PRIMARY KEY (`performance_id`),
  INDEX `idx_performance_venue_id` (`venue_id`),
  CONSTRAINT `fk_performance_venue` FOREIGN KEY (`venue_id`) REFERENCES `venue` (`venue_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. 좌석 테이블 (Seat)
-- 장소별 물리적인 좌석 배치를 정의합니다.
CREATE TABLE `seat` (
  `seat_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '좌석 ID',
  `venue_id` BIGINT NOT NULL COMMENT '장소 ID',
  `seat_label` VARCHAR(50) NOT NULL COMMENT '좌석 번호 (예: A-1, B-12)',
  PRIMARY KEY (`seat_id`),
  UNIQUE INDEX `uk_venue_seat` (`venue_id`, `seat_label`),
  CONSTRAINT `fk_seat_venue` FOREIGN KEY (`venue_id`) REFERENCES `venue` (`venue_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. 좌석 등급별 가격 테이블 (Seat Type Price)
-- 특정 공연의 좌석 등급(VIP, R, S 등)에 따른 가격을 관리합니다.
CREATE TABLE `seat_type_price` (
  `seat_type_price_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '좌석 등급 가격 ID',
  `performance_id` BIGINT NOT NULL COMMENT '공연 ID',
  `seat_type` VARCHAR(50) NOT NULL COMMENT '좌석 등급',
  `price` INT NOT NULL COMMENT '가격',
  PRIMARY KEY (`seat_type_price_id`),
  UNIQUE INDEX `uk_performance_seat_type` (`performance_id`, `seat_type`),
  CONSTRAINT `fk_stp_performance` FOREIGN KEY (`performance_id`) REFERENCES `performance` (`performance_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. 공연 옵션 테이블 (Option)
-- 공연의 날짜 및 시간(회차) 정보를 트리 구조로 저장합니다.
CREATE TABLE `option` (
  `option_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '옵션 ID',
  `performance_id` BIGINT NOT NULL COMMENT '공연 ID',
  `parent_option_id` BIGINT DEFAULT NULL COMMENT '부모 옵션 ID (날짜 옵션이 시간 옵션의 부모)',
  `type` VARCHAR(20) NOT NULL COMMENT '옵션 타입 (DATE | TIME)',
  `value` VARCHAR(100) NOT NULL COMMENT '값 (예: 2025-09-01, 19:30)',
  `display_order` INT DEFAULT 0 COMMENT '정렬 순서',
  `status` VARCHAR(20) DEFAULT 'ACTIVE' COMMENT '상태 (ACTIVE, INACTIVE)',
  PRIMARY KEY (`option_id`),
  UNIQUE INDEX `uk_option_hierarchy` (`performance_id`, `parent_option_id`, `type`, `value`),
  INDEX `idx_option_performance` (`performance_id`),
  INDEX `idx_option_parent` (`parent_option_id`),
  INDEX `idx_option_type` (`type`),
  INDEX `idx_option_status` (`status`),
  CONSTRAINT `fk_option_performance` FOREIGN KEY (`performance_id`) REFERENCES `performance` (`performance_id`),
  CONSTRAINT `fk_option_parent` FOREIGN KEY (`parent_option_id`) REFERENCES `option` (`option_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. 티켓 테이블 (Ticket)
-- 특정 회차의 특정 좌석에 대한 실제 예매 정보를 관리합니다.
CREATE TABLE `ticket` (
  `ticket_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '티켓 ID',
  `performance_id` BIGINT NOT NULL COMMENT '공연 ID',
  `option_id` BIGINT NOT NULL COMMENT '회차 옵션 ID (최하위 TIME 옵션)',
  `seat_id` BIGINT NOT NULL COMMENT '좌석 ID',
  `seat_type` VARCHAR(50) NOT NULL COMMENT '공연 기준 좌석 등급',
  `owner_user_id` VARCHAR(100) DEFAULT NULL COMMENT '현재 소유 유저 ID',
  `reservation_no` VARCHAR(100) DEFAULT NULL COMMENT '예매 번호 (스냅샷)',
  `payment_id` BIGINT DEFAULT NULL COMMENT '결제 서비스 참조 ID',
  `status` VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE' COMMENT '상태 (AVAILABLE, ISSUED, TRANSFER_LOCKED, USED, CANCELLED, EXPIRED)',
  `price` INT NOT NULL COMMENT '확정 금액 스냅샷',
  `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '생성일',
  `updated_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '최종 수정일',
  PRIMARY KEY (`ticket_id`),
  UNIQUE INDEX `uk_option_seat` (`option_id`, `seat_id`),
  INDEX `idx_ticket_performance` (`performance_id`),
  INDEX `idx_ticket_owner_status` (`owner_user_id`, `status`),
  INDEX `idx_ticket_reservation_no` (`reservation_no`),
  INDEX `idx_ticket_payment_id` (`payment_id`),
  INDEX `idx_ticket_status_updated` (`status`, `updated_at`),
  CONSTRAINT `fk_ticket_performance` FOREIGN KEY (`performance_id`) REFERENCES `performance` (`performance_id`),
  CONSTRAINT `fk_ticket_option` FOREIGN KEY (`option_id`) REFERENCES `option` (`option_id`),
  CONSTRAINT `fk_ticket_seat` FOREIGN KEY (`seat_id`) REFERENCES `seat` (`seat_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. 티켓 히스토리 테이블 (Ticket History)
-- 티켓의 구매, 환불, 교환 등 모든 상태 변경 이력을 통합 관리합니다.
CREATE TABLE `ticket_history` (
  `history_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '히스토리 ID',
  `ticket_id` BIGINT NOT NULL COMMENT '티켓 ID',
  `event_type` VARCHAR(50) NOT NULL COMMENT '이벤트 유형 (PURCHASE, REFUND, SWAP, USE, CANCEL, EXPIRED)',
  `occurred_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '이벤트 발생 일시',
  `from_user_id` VARCHAR(100) DEFAULT NULL COMMENT '이전 소유자 ID (SWAP 시)',
  `to_user_id` VARCHAR(100) DEFAULT NULL COMMENT '현재 소유자 ID',
  `reservation_no` VARCHAR(100) DEFAULT NULL COMMENT '당시 예매 번호',
  `payment_id` BIGINT DEFAULT NULL COMMENT '당시 결제 ID',
  `status_snapshot` VARCHAR(20) COMMENT '이벤트 직후 티켓 상태',
  `ref_swap_id` BIGINT DEFAULT NULL COMMENT '교환 서비스 트랜잭션 ID',
  `ref_payment_id` BIGINT DEFAULT NULL COMMENT '결제 서비스 트랜잭션 ID',
  PRIMARY KEY (`history_id`),
  INDEX `idx_history_ticket_time` (`ticket_id`, `occurred_at`),
  INDEX `idx_history_event_time` (`event_type`, `occurred_at`),
  INDEX `idx_history_from_user` (`from_user_id`, `occurred_at`),
  INDEX `idx_history_to_user` (`to_user_id`, `occurred_at`),
  INDEX `idx_history_ref_swap` (`ref_swap_id`),
  INDEX `idx_history_ref_payment` (`ref_payment_id`),
  INDEX `idx_history_res_no` (`reservation_no`),
  CONSTRAINT `fk_history_ticket` FOREIGN KEY (`ticket_id`) REFERENCES `ticket` (`ticket_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;