# Contract/Mock + Error Standard 로컬 검증

## 실행

```powershell
./gradlew bootRun --args='--spring.profiles.active=local'
```

## 실행/확인 절차

1) `.env`에 모드 설정
```
TICKETING_MOCK_MODE=SUCCESS
```

2) local 프로필로 실행
```powershell
./gradlew bootRun --args='--spring.profiles.active=local'
```

3) 호출해서 확인
```powershell
curl http://localhost:8080/dev/ticketing/swap
```

4) 실패 케이스로 바꾸고 재실행
```
TICKETING_MOCK_MODE=PRICE_MISMATCH
```
```powershell
./gradlew bootRun --args='--spring.profiles.active=local'
```
```powershell
curl http://localhost:8080/dev/ticketing/swap
```

## Git Bash 기준 실행/확인

1) `.env`에 모드 설정
```bash
echo "TICKETING_MOCK_MODE=SUCCESS" >> ..env
```

2) local 프로필로 실행
```bash
./gradlew bootRun --args='--spring.profiles.active=local'
```

3) 호출해서 확인
```bash
curl http://localhost:8080/dev/ticketing/swap
```

4) 실패 케이스로 바꾸고 재실행
```bash
echo "TICKETING_MOCK_MODE=PRICE_MISMATCH" >> ..env
```
```bash
./gradlew bootRun --args='--spring.profiles.active=local'
```
```bash
curl http://localhost:8080/dev/ticketing/swap
```

## 성공 케이스

```
TICKETING_MOCK_MODE=SUCCESS
```

- 호출: `GET /dev/ticketing/swap`
- 기대: 200 + TicketingSwapResponse

## 실패 케이스

```
TICKETING_MOCK_MODE=PRICE_MISMATCH
TICKETING_MOCK_MODE=STATE_INVALID
TICKETING_MOCK_MODE=ALREADY_TRADED
TICKETING_MOCK_MODE=LOCK_TIMEOUT
```

- 호출: `GET /dev/ticketing/swap`
- 기대: 409 + ErrorResponse
- errorCode 매핑: `S2001`, `S2002`, `S2003`, `S2004`

## 잘못된 모드 값

```
TICKETING_MOCK_MODE=WRONG_VALUE
```

- LocalTicketingClient가 warn 로그를 남기고 SUCCESS로 fallback
- 호출: `GET /dev/ticketing/swap`
- 기대: 200 + TicketingSwapResponse

## 헬스 체크

- `GET /actuator/health` → `UP`
