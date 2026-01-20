# Payment 개발 작업 목록

## 작업 순서
1. PR1: 결제 도메인 모델/리포지토리/테스트 베이스라인 구축
2. PR2: 결제 준비(POST /payments/prepare) API + 멱등성/검증
3. PR3: 결제 승인(POST /payments/confirm) + PG 승인 어댑터
4. PR4: 결제 취소(POST /payments/{id}/cancel) + 취소 정책
5. PR5: PaymentConfirmed 이벤트 발행 + 재시도/보상 전략

## PR1 변경 범위
- 엔티티: `payment` 테이블 ERD 기준으로 필드 정합
- JSON 스냅샷(`seat_labels`) 저장 컨버터 추가
- 리포지토리 기본 조회 메서드 추가
- H2 기반 리포지토리 테스트 추가/수정
