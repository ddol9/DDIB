-- 1. 장소 데이터 (Venue)
INSERT INTO venue (name, address, capacity) VALUES 
('서울 예술의 전당', '서울특별시 서초구 남부순환로 2406', 2500),
('올림픽체조경기장', '서울특별시 송파구 올림픽로 424', 15000);

-- 2. 공연 데이터 (Performance)
INSERT INTO performance (venue_id, category, title, description, start_date, end_date, max_tickets_per_user, performance_img, booking_start_date, booking_end_date) VALUES 
(1, 'MUSICAL', '오페라의 유령', '전설적인 뮤지컬의 귀환', '2026-03-01', '2026-04-30', 4, "https://i.namu.wiki/i/MRi4QNUMhWWq1Mc10JHQahMgFfZkd8NhrnkXxoppVhyrIyH2oTlfL94MJ1mDEEaMqdXihVbs61YmyT5fStY_7g.webp", '2026-02-01 10:00:00', '2026-02-28 23:59:59'),
(2, 'CONCERT', '2026 K-POP 페스티벌', '글로벌 아이돌의 대규모 콘서트', '2026-05-15', '2026-05-17', 2, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTbnaO1LI7QWYTGCvXSK6yTlsSCsxoqIqj0cA&s", '2026-04-01 20:00:00', '2026-05-10 23:59:59'),
(1, 'PLAY', '햄릿', '셰익스피어 4대 비극의 정수', '2026-11-10', '2026-11-30', 4, "https://contents.kyobobook.co.kr/sih/fit-in/400x0/pdt/9791191200409.jpg", '2026-10-10 13:00:00', '2026-11-08 23:59:59'),
(1, 'MUSICAL', '레미제라블', '빅토르 위고의 걸작 뮤지컬', '2026-06-01', '2026-08-30', 4, "https://i.namu.wiki/i/nQQ6Xf_5VPGTTj8Mcn_gtGAIdagco6JVA0m2cQvx3k5vDfRpWbVZ_MhVu3fceEYcl3_X5cqI8-T9z_X8rk9PUw.webp", '2026-05-01 14:00:00', '2026-05-31 23:59:59'),
(1, 'MUSICAL', '지킬 앤 하이드', '인간의 양면성을 다룬 스릴러 뮤지컬', '2026-10-15', '2026-12-31', 4, "https://i.namu.wiki/i/EvejpmhdIWrLWMTidwNREqKLMZSdg1aV68HvegOzsRb-FL1p_mYU7nvkNOytOFjBpw7Le3Gg-cJl6zOjanzdSA.webp", '2026-09-15 14:00:00', '2026-10-10 23:59:59'),
(2, 'CONCERT', '아이돌 윈터 콘서트', '연말 특집 스페셜 라이브', '2026-12-24', '2026-12-25', 2, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQUhEdqZ-BQ30h_QKtqBerfAQaibSdw4iVGog&s", '2026-11-20 20:00:00', '2026-12-20 23:59:59'),
(1, 'PLAY', '고도를 기다리며', '현대 부조리 연극의 대표작', '2026-07-05', '2026-07-20', 4, "https://cdn.ikoreanspirit.com/news/photo/202308/73025_77008_3122.jpg", '2026-06-05 10:00:00', '2026-07-01 23:59:59'),
(1, 'MUSICAL', '시카고', '화려한 재즈와 풍자의 무대', '2026-02-15', '2026-03-15', 4, "https://i.namu.wiki/i/0tPJzm4pdNN2_LenyFXH3MsL7Qa-vbxhwDEJac3fzsNqLlm8Kv-QFGyHsqug8RIbM9iK_DwvxtMqw8JL0b6NbQ.webp", '2026-01-15 11:00:00', '2026-02-10 23:59:59'),
(2, 'CONCERT', '밴드 락 페스타', '전국 유명 인디 밴드 총집합', '2026-08-20', '2026-08-22', 4, "https://dgmbc.com/storage/news/2024/08/19/095713-E45B-1711-AFFE-UMINQ4GW5R3HPJBA59WO.png", '2026-07-20 19:00:00', '2026-08-15 23:59:59');

-- 1. 오페라의 유령 (performance_id: 1)
INSERT INTO `option` (performance_id, parent_option_id, type, value, display_order) VALUES (1, NULL, 'DATE', '2026-03-01', 1); -- option_id: 1
INSERT INTO `option` (performance_id, parent_option_id, type, value, display_order) VALUES (1, 1, 'TIME', '14:00', 1);
INSERT INTO `option` (performance_id, parent_option_id, type, value, display_order) VALUES (1, 1, 'TIME', '19:00', 2);

-- 2. 2026 K-POP 페스티벌 (performance_id: 2)
INSERT INTO `option` (performance_id, parent_option_id, type, value, display_order) VALUES (2, NULL, 'DATE', '2026-05-15', 1); -- option_id: 4 (예상)
INSERT INTO `option` (performance_id, parent_option_id, type, value, display_order) VALUES (2, 4, 'TIME', '18:00', 1);
INSERT INTO `option` (performance_id, parent_option_id, type, value, display_order) VALUES (2, NULL, 'DATE', '2026-05-16', 2); -- option_id: 6
INSERT INTO `option` (performance_id, parent_option_id, type, value, display_order) VALUES (2, 6, 'TIME', '17:00', 1);

-- 3. 햄릿 (performance_id: 3)
INSERT INTO `option` (performance_id, parent_option_id, type, value, display_order) VALUES (3, NULL, 'DATE', '2026-11-10', 1);
INSERT INTO `option` (performance_id, parent_option_id, type, value, display_order) VALUES (3, LAST_INSERT_ID(), 'TIME', '15:00', 1);
INSERT INTO `option` (performance_id, parent_option_id, type, value, display_order) VALUES (3, NULL, 'DATE', '2026-11-11', 2);
INSERT INTO `option` (performance_id, parent_option_id, type, value, display_order) VALUES (3, LAST_INSERT_ID(), 'TIME', '19:30', 1);

-- 4. 레미제라블 (performance_id: 4)
INSERT INTO `option` (performance_id, parent_option_id, type, value, display_order) VALUES (4, NULL, 'DATE', '2026-06-01', 1);
INSERT INTO `option` (performance_id, parent_option_id, type, value, display_order) VALUES (4, LAST_INSERT_ID(), 'TIME', '14:30', 1);
INSERT INTO `option` (performance_id, parent_option_id, type, value, display_order) VALUES (4, NULL, 'DATE', '2026-06-02', 2);
INSERT INTO `option` (performance_id, parent_option_id, type, value, display_order) VALUES (4, LAST_INSERT_ID(), 'TIME', '19:00', 1);

-- 5. 지킬 앤 하이드 (performance_id: 5)
INSERT INTO `option` (performance_id, parent_option_id, type, value, display_order) VALUES (5, NULL, 'DATE', '2026-10-15', 1);
INSERT INTO `option` (performance_id, parent_option_id, type, value, display_order) VALUES (5, LAST_INSERT_ID(), 'TIME', '20:00', 1);
INSERT INTO `option` (performance_id, parent_option_id, type, value, display_order) VALUES (5, NULL, 'DATE', '2026-10-16', 2);
INSERT INTO `option` (performance_id, parent_option_id, type, value, display_order) VALUES (5, LAST_INSERT_ID(), 'TIME', '15:00', 1);

-- 6. 아이돌 윈터 콘서트 (performance_id: 6)
INSERT INTO `option` (performance_id, parent_option_id, type, value, display_order) VALUES (6, NULL, 'DATE', '2026-12-24', 1);
INSERT INTO `option` (performance_id, parent_option_id, type, value, display_order) VALUES (6, LAST_INSERT_ID(), 'TIME', '19:00', 1);
INSERT INTO `option` (performance_id, parent_option_id, type, value, display_order) VALUES (6, NULL, 'DATE', '2026-12-25', 2);
INSERT INTO `option` (performance_id, parent_option_id, type, value, display_order) VALUES (6, LAST_INSERT_ID(), 'TIME', '18:00', 1);

-- 7. 고도를 기다리며 (performance_id: 7)
INSERT INTO `option` (performance_id, parent_option_id, type, value, display_order) VALUES (7, NULL, 'DATE', '2026-07-05', 1);
INSERT INTO `option` (performance_id, parent_option_id, type, value, display_order) VALUES (7, LAST_INSERT_ID(), 'TIME', '16:00', 1);
INSERT INTO `option` (performance_id, parent_option_id, type, value, display_order) VALUES (7, 7, 'TIME', '20:00', 2); -- 부모 ID 수동 확인 필요

-- 8. 시카고 (performance_id: 8)
INSERT INTO `option` (performance_id, parent_option_id, type, value, display_order) VALUES (8, NULL, 'DATE', '2026-02-15', 1);
INSERT INTO `option` (performance_id, parent_option_id, type, value, display_order) VALUES (8, LAST_INSERT_ID(), 'TIME', '14:00', 1);
INSERT INTO `option` (performance_id, parent_option_id, type, value, display_order) VALUES (8, LAST_INSERT_ID() - 1, 'TIME', '19:30', 2);

-- 9. 밴드 락 페스타 (performance_id: 9)
INSERT INTO `option` (performance_id, parent_option_id, type, value, display_order) VALUES (9, NULL, 'DATE', '2026-08-20', 1);
INSERT INTO `option` (performance_id, parent_option_id, type, value, display_order) VALUES (9, LAST_INSERT_ID(), 'TIME', '13:00', 1);
INSERT INTO `option` (performance_id, parent_option_id, type, value, display_order) VALUES (9, LAST_INSERT_ID() - 1, 'TIME', '18:00', 2);

-- 3. 좌석 데이터 (Seat)
-- VVIP 좌석 : A, B석 1~10까지 10개
-- VIP 좌석 : C, D, E석 1~12까지 12개
-- R 좌석 : F, G, H석 1~14까지 14개

-- 4. 좌석 등급별 가격 (Seat Type Price)
-- 공연 1(오페라의 유령) 가격 정책
INSERT INTO seat_type_price (performance_id, seat_type, price) VALUES 
(1, 'VVIP', 240000),
(1, 'VIP', 180000),
(1, 'R', 150000);