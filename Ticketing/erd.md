Project ticketing {
database_type: "MySQL"
}

Table venue {
venue_id bigint [pk]
name varchar
address varchar
capacity int
created_at timestamp
}

Table performance {
performance_id bigint [pk]
venue_id bigint
category varchar
title varchar
description text
start_date date
end_date date
max_tickets_per_user int [default: 4]  // 예매 한정
performance_img varchar                // 공연 이미지
created_at timestamp

indexes {
(venue_id)
}
}

Table seat {
seat_id bigint [pk]
venue_id bigint
seat_label varchar          // A-1, B-12

indexes {
(venue_id, seat_label) [unique]
}
}

Table seat_type_price {
seat_type_price_id bigint [pk]
performance_id bigint
seat_type varchar           // VIP, R, S
price int

indexes {
(performance_id, seat_type) [unique]
}
}

Table option {       // 공연의 날짜/시간(회차) 선택지 트리
option_id bigint [pk]
performance_id bigint
parent_option_id bigint
type varchar                // DATE | TIME
value varchar               // 2025-09-01 / 19:30
display_order int
status varchar              // ACTIVE, INACTIVE

indexes {
(performance_id, parent_option_id, type, value) [unique]
(performance_id)
(parent_option_id)
(type)
(status)
}
}

Table ticket {  // 특정 회차의 특정 좌석 티켓
ticket_id bigint [pk]

performance_id bigint
option_id bigint            // ⭐ 항상 말단 옵션(TIME) — 비즈니스 로직에서 보장
seat_id bigint
seat_type varchar           // 공연 기준 좌석 등급

owner_user_id varchar       // 예매 전 NULL
reservation_no varchar      // ⭐ 예매번호 스냅샷(현재 소유자 기준) - swap 시 서로 스왑
payment_id bigint           // Payment 서비스 ID - swap 시 서로 스왑(현재 소유자 기준)

status varchar              // AVAILABLE (예매 전), ISSUED (예매 후), TRANSFER_LOCKED (교환 시 잠금), USED, CANCELLED, EXPIRED
price int                   // seat_type_price에서 복사된 스냅샷\

created_at timestamp        
updated_at timestamp        // 소유권/상태/예매번호 변경 시간

indexes {
(option_id, seat_id) [unique]
(performance_id)
(owner_user_id, status)   // 내 티켓 목록 + 상태필터
(reservation_no)          // 예매번호로 티켓 조회
(payment_id)              // 결제ID로 티켓 조회/운영
(status, updated_at)      // 상태별 최신 변경 추적(운영)  
}
}

/*
✅ 통합 히스토리(최적):
- 구매/환불/교환/사용/취소/만료 등 모든 이벤트를 한 테이블에 기록
- 이벤트 발생 시점의 "현재값"을 스냅샷으로 남겨서
  (예매번호/결제ID가 SWAP으로 스왑돼도) 타임라인 복원이 가능
  */
  Table ticket_history {
  history_id bigint [pk]

ticket_id bigint

event_type varchar          // PURCHASE, REFUND, SWAP, USE, CANCEL, EXPIRED ...
occurred_at timestamp       // 구매일자/환불일자/교환일자 전부 여기로

// 소유권 이동(주로 SWAP)
from_user_id varchar        // SWAP일 때 필수
to_user_id varchar          // SWAP일 때 필수

// 이벤트 당시 스냅샷 (현재 소유자 기준 값)
reservation_no varchar(50)
payment_id bigint
status_snapshot varchar     // 이벤트 직후의 ticket.status (예: ISSUED, USED 등)

// 외부/타 서비스 참조(논리 참조)
ref_swap_id bigint          // SWAP일 때 swap_id (FK ❌)
ref_payment_id bigint       // PURCHASE/REFUND일 때 결제서비스 트랜잭션 ID (FK ❌)

indexes {
(ticket_id, occurred_at)      // 티켓 타임라인 조회 (최우선)
(event_type, occurred_at)     // 이벤트별 집계/조회
(from_user_id, occurred_at)
(to_user_id, occurred_at)
(ref_swap_id)                 // swap_id로 역추적
(ref_payment_id)              // 결제 트랜잭션으로 역추적
(reservation_no)              // 예매번호 기준 타임라인 추적
}
}

Ref: venue.venue_id < performance.venue_id
Ref: venue.venue_id < seat.venue_id

Ref: performance.performance_id < seat_type_price.performance_id
Ref: performance.performance_id < option.performance_id
Ref: option.option_id < option.parent_option_id

Ref: performance.performance_id < ticket.performance_id
Ref: option.option_id < ticket.option_id
Ref: seat.seat_id < ticket.seat_id

Ref: ticket.ticket_id < ticket_history.ticket_id