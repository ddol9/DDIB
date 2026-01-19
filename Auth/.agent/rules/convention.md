---
trigger: always_on
---

# 📘 AGENTS.md

## 0. Basic Rule

- 모든 문서는 한글로 작성한다.
- .gitignore을 반드시 지킨다.
- 커밋, 푸시는 반드시 허가 후 진행한다.

## 1. Spring Boot Code Convention

- laungauge: java21
- framework: springboot 4.0.1
- database: mysql8.4.7 LTS, redis-cli 7.0.8
- deploy os: ubuntu

### 코드 스타일 (Code Style)

- **Java/Spring Boot**
    - 클래스: `PascalCase`
    - 메서드/변수: `camelCase`
    - 최대 라인 길이: 120자
    - 들여쓰기: 4 spaces
    - `@Override` 반드시 명시
    - `Optional`은 **반환 타입**으로만 사용
- **Entity**
    - `Setter` 사용 금지 → Builder/생성자 활용
    - 연관관계는 기본 `FetchType.LAZY`
    - PK는 `Long` 사용
- **DI**
    - 의존성 주입은 기본적으로 Lombok `@RequiredArgsConstructor` 기반 **생성자 주입**을 사용한다.
    - 테스트 등 특수 케이스에서만 명시적 생성자/필드 주입을 고려한다.
- **트랜잭션**
    - `@Transactional`은 **서비스 계층에서만 허용**

---

### 패키지 구조 (Package Structure)

```
com.example.project
├─ domain
│   └─ user
│       ├─ entity
│       ├─ repository
│       ├─ service
│       ├─ controller
│       └─ exception
└─ global
    ├─ config
    ├─ exception
    └─ util
```

- 도메인 단위 패키징
- 공통 모듈은 `global`에 배치
- 패키지명은 **단수형**

---

### 네이밍 규칙 (Naming Convention)

- **Controller**: `UserController`
- **Service**: `UserService`, `UserServiceImpl`
- **Repository**: `UserRepository`
- **DTO**: `UserRequest`, `UserResponse`
- **Exception**: `UserNotFoundException`

### Repository 구현 방식

### 1. 기본 CRUD (JpaRepository)

- 모든 엔티티는 JpaRepository를 상속한 Repository를 가진다.
- 단순 CRUD, 단일 조회에는 JpaRepository 기본 메서드를 활용한다.
- 실무에서는 Optional<T> 반환을 기본으로 한다.

### 2. 커스텀 Repository

- 복잡한 조회나 동적 쿼리는 Custom Repository를 분리한다.
- Querydsl을 사용해 타입 안전성과 유지보수성을 확보한다.
- Repository 인터페이스는 JpaRepository + Custom Repository 조합을 기본으로 한다.

### 3. CQRS (필요 시 적용)

- 읽기/쓰기 트래픽이 많은 서비스라면 조회용 QueryRepository 와 저장용 CommandRepository 로 분리한다.
- 조회는 DTO Projection 기반으로 작성하여 불필요한 엔티티 로딩을 줄인다.
- 작은 프로젝트에서는 과설계이므로 필요한 API에만 선택적으로 적용한다.

### 4. INSERT 전략

- save() / saveAll() 호출 시 엔티티 개수만큼 INSERT 발생 → 대량 처리 시 비효율적이다.
- hibernate.jdbc.batch_size 를 설정하여 Batch Insert를 적용한다.
- Custom Repository에서는 flush()/clear() 주기를 제어해 메모리 사용량을 최적화한다.
- 대량 적재가 필요한 경우 Native Query 벌크 Insert로 처리한다.

### Service 계층 규칙

- 트랜잭션 단위는 Service에서 관리 (`@Transactional(readOnly = true)`)
- 생성/수정/삭제 메서드에는 `@Transactional` 적용
- DTO 변환 책임은 Service에서 담당
- Repository 호출 시 예외 발생 시 → 도메인별 `CustomException` 변환 후 throw
- 비즈니스 로직은 반드시 Service 계층에 위치
- Controller와 Repository에는 비즈니스 로직 두지 않는다.

---

### 예외 처리 설계

- **도메인 분리식 (방식 B)** 적용
    - 공통 에러코드: `CommonErrorCode`
    - 도메인별 에러코드: `UserErrorCode`, `AuthErrorCode` 등
    - 각 도메인별 예외 클래스는 해당 도메인 ErrorCode 포함

---

### ErrorResponse 표준 구조

```
{
  "timestamp": "2025-10-04T12:34:56",
  "statusCode": 401,
  "errorCode": "A1001",
  "message": "비밀번호가 올바르지 않습니다.",
  "path": "/auth/login/email"
}

```

---

### ErrorCode 설계 규칙

- `enum`으로 정의, 공통 인터페이스 `ErrorCode` 구현
- 코드 + 메시지 + HTTP 상태 포함

**예시) ErrorCode 인터페이스**

```
public interface ErrorCode {
    String getCode();
    String getMessage();
    int getStatus();
}

```

---

### CommonErrorCode

```
public enum CommonErrorCode implements ErrorCode {
    INTERNAL_SERVER_ERROR("C1000", "서버 내부 오류", 500),
    INVALID_REQUEST("C1001", "잘못된 요청", 400),
    UNAUTHORIZED("C1002", "인증 필요", 401),
    FORBIDDEN("C1003", "접근 불가", 403);
}

```

---

### UserErrorCode

```
public enum UserErrorCode implements ErrorCode {
    USER_NOT_FOUND("U1001", "사용자를 찾을 수 없습니다.", 404),
    DUPLICATE_EMAIL("U1002", "이미 등록된 이메일입니다.", 400),
    INVALID_PASSWORD("U1003", "비밀번호가 올바르지 않습니다.", 401);
}

```

---

### CustomException

```
public class CustomException extends RuntimeException {
    private final ErrorCode errorCode;
    public CustomException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }
    public ErrorCode getErrorCode() { return errorCode; }
}

```

---

### DTO & Validation

- Controller 계층에서는 Entity 직접 반환 금지 → DTO 사용
- DTO 네이밍: `UserRequest`, `UserResponse`
- Validation: `javax.validation` 사용

```
@NotNull
@Email
private String email;

```

---

### 로깅 (Logging)

- `System.out.println` 금지 → `Slf4j` 사용
- 로그 레벨 규칙
    - `DEBUG`: 개발용 상세 로그
    - `INFO`: 상태/흐름
    - `WARN`: 비정상 징후
    - `ERROR`: 치명적 오류
- 민감정보(비밀번호, 토큰 등) 로그 출력 금지

---

### 테스트 (Test Convention)

- JUnit5 + AssertJ
- 테스트 메서드 네이밍: `should_동작_when_조건`
- Given-When-Then 패턴 유지
- **단위 테스트**: `@ExtendWith(MockitoExtension.class)`
- **통합 테스트**: `@SpringBootTest`
- Test DB: H2 또는 Docker 기반 MySQL
- MockMvc 사용 시 `jsonPath` 기반 검증

---

### 기타 규칙 (Misc)

- Lombok: `@Data` 금지 → `@Getter`, `@Builder` 조합 사용
- 상수는 `public static final` + UPPER_SNAKE_CASE
- 매직 넘버 금지 → 상수화
- `equals` & `hashCode`는 PK 기반 구현
- Controller 응답은 `ResponseEntity<T>`로 감싸기

---

## 3. TDD 원칙

- **테스트 코드 먼저 작성 후 기능 구현**
- 단위 테스트 커버리지: **70% 이상 목표**
- CI에서 `./gradlew test` 자동 실행, 실패 시 머지 불가

---

## 6. 환경변수 관리

- 루트 경로 `.env` 파일에 민감정보를 관리하고 Git에 커밋하지 않는다.
- `application.yml`에서 `spring.config.import=optional:file:.env[.properties]`를 선언해 `.env` 값을 불러온다.
- 환경별 세부 설정이 필요하면 `application-{profile}.yml`을 작성하되, 해당 파일은 Git에 포함하지 않는다.
- 공유가 필요한 기본 값은 `.env.example`로 안내하며, 실제 배포 환경 변수는 Secret Manager 또는 OS 환경 변수에 배포한다.

## 7. 보안 규칙

- 비밀번호, 토큰, 개인정보는 로그 출력 금지
- 환경변수는 `.env` 또는 Secret Manager에서 관리
- JWT/세션 키, API Key 등 민감정보는 `application-*.yml`이 아닌 OS 환경변수로 주입
- DB 계정은 최소 권한 원칙 적용
- 외부 서비스 연동 시 반드시 HTTPS 사용

## 9. OAuth2 인증 준비 지침

- Gradle 의존성: `spring-boot-starter-oauth2-client`, `spring-boot-starter-validation`, `io.jsonwebtoken:jjwt-*`, `spring-boot-configuration-processor`를 포함한다.
- 도메인: `User`와 `UserOAuthAccount`(provider + providerUserId 복합 유니크, email 저장) 엔티티를 기본으로 사용한다.
- Redis 키 전략: `auth:refresh-token:user:{userId}`와 `auth:refresh-token:rotation:{tokenId}` 패턴을 따른다.
- JWT 설정은 `jwt.*` prefix 아래 issuer/secret/validity를 명시하고 환경 변수에서 값을 주입한다.

## 10. JPA - 엔티티 생성 규칙 (Entity Convention)

### 1) 공통 규칙

- 모든 엔티티는 `@Entity` + `@Table` 반드시 선언
- `@NoArgsConstructor(access = AccessLevel.PROTECTED)` 기본 적용
- **엔티티 생성은 new 또는 Builder 직접 호출을 금지** → 반드시 별도의 생성 메서드(`createXxx`) 사용
- 불변성이 중요한 필드는 `final` 권장
- Lombok은 `@Getter`, `@Builder`, `@AllArgsConstructor(access = AccessLevel.PRIVATE)` 조합만 사용하며 (`@Data` 금지), 별도의 public 생성자는 작성하지 않는다.

### 2) 생성 메서드 (Factory Method)

- 엔티티마다 `public static createXxx(...)` 형태의 정적 팩토리 메서드를 제공한다
- 생성 로직은 도메인 요구사항을 반영하여 캡슐화
- 예시:

```
  @Entity
  @Getter
  @NoArgsConstructor(access = AccessLevel.PROTECTED)
  @Builder(access = AccessLevel.PROTECTED)
  public class User {

      @Id
      @Column(columnDefinition = "BINARY(16)")
      private UUID id;

      private String email;

      @Builder
      private User(UUID id, String email) {
      this.id = id;
      this.email = email;
      }

      public static User create(String email) {
      return User.builder()
      .id(UUID.randomUUID())
      .email(email)
      .build();
      }
  }

```

### 3) Primary Key

- PK는 **Long(auto increasement)** 사용
- DB 저장 시 `BIGINT` 또는 동등한 형태로 저장
- PK 생성은 Hibernate/DB에 위임
    - @GeneratedValue(strategy = GenerationType.IDENTITY) 활용
    - 도메인 코드에서는 PK를 직접 할당하지 않고, 영속화 시점에 DB/Hibernate가 채번

### 4) 연관관계

- 연관관계는 **지연로딩(LAZY)** 기본
- 다대일(ManyToOne) 관계는 반드시 `@JoinColumn(name = "...")` 지정
- 일대다(OneToMany) 컬렉션은 `mappedBy` 사용
- 양방향 연관관계는 최소화, 필요 시 `toString()/equals/hashCode`에서 컬렉션 제외
- `User`와 `UserGrowth`는 일대일 연관관계로 고정 매핑한다.

### 5) 생성/수정 시간 관리

- `@EntityListeners(AuditingEntityListener.class)` 적용
- `@CreatedDate`, `@LastModifiedDate` 사용
- 모든 엔티티는 `BaseTimeEntity` 추상 클래스 상속
- `BaseTimeEntity`가 동일한 컬럼을 제공하는 경우 `@AttributeOverrides`는 추가하지 않는다.

### 6) 상태값(Enum) 관리

- 상태값은 문자열(Enum)로 관리, DB에는 `@Enumerated(EnumType.STRING)`
- Enum 값은 **영문 대문자 스네이크케이스** (`ACTIVE`, `INACTIVE`)

### 7) 컬렉션(Collection) 필드

- `List`, `Set` 등은 `new ArrayList<>()`, `new HashSet<>()` 등으로 초기화
- 값 타입 컬렉션은 `@ElementCollection` 또는 Embeddable 로 분리

### 9) Validation

- 엔티티 필드에는 최소한의 Bean Validation (`@NotNull`, `@Email` 등) 적용
- 비즈니스 규칙 검증은 Service 계층에서 처리

### 10) equals & hashCode

- 엔티티 식별자(PK) 기반으로 구현
- 컬렉션/연관관계 필드는 포함하지 않는다

### 11) 네이밍 규칙

- 엔티티 클래스명은 단수형 (`User`, `Order`)
- 테이블명은 snake_case 단수형 (`user`, `order`)
- 컬럼명은 snake_case, 축약어 지양

### 12) 도메인 특화 규칙

- `thumbnailUrl` 등 단일 이미지 컬럼을 사용하지 않고, 이미지 메타데이터는 전용 이미지 엔티티와 1:N 연관관계로 관리한다.
- 이벤트, 커뮤니티 포스트, 스토어 아이템 도메인은 공통 이미지 테이블(또는 전용 이미지 엔티티)을 사용하여 일대다 관계를 유지한다.
- 커뮤니티 게시글의 `tag` 필드는 `category` 개념으로 치환하며, 카테고리는 전용 테이블 또는 Enum 컬렉션으로 분리한다.
- 이벤트 도메인의 `shortDescription`, `longDescription` 필드는 제거하고 단일 `description` 필드만 유지한다.

## 11. Swagger / OpenAPI 문서화 규칙

### 📘 목적

- Swagger 문서를 **자동화하고, 컨트롤러 코드에서 분리**한다.
- 각 도메인(`user`, `event`, `admin`)에서 자체적으로 문서를 관리한다.
- `@ApiDoc` 어노테이션을 통해 Swagger 명세를 간결히 구성한다.
- 모든 문서는 **한글 기준**으로 작성한다.

---

### 📁 디렉토리 구조 예시 (Swagger 전용)

```
com.ssasinsa.wearagain
├─ domain
│ ├─ auth
│ │ ├─ controller
│ │ ├─ service
│ │ ├─ entity
│ │ ├─ repository
│ │ ├─ exception
│ │ └─ docs
│ │     ├─ UserApiDocs.java
│ │     └─ UserExamples.java
│ ├─ event
│   └─ docs
│       ├─ EventApiDocs.java
│       └─ EventExamples.java
│
└─ global
    └─ docs
    ├─ annotation
    │ └─ ApiDoc.java
    └─ config
        ├─ ApiDocCustomizer.java
        └─ SwaggerConfig.java

```

---

### 커스텀 어노테이션 정의

- `global/docs/annotation/ApiDoc` 어노테이션을 사용해 summary/description/예시/응답 스키마를 정의한다.
- Controller에서는 해당 어노테이션 또는 도메인 전용 메타 어노테이션(`@UserApiDocs.GetProfile` 등)을 활용해 문서 메타데이터를 선언한다.
- `ApiDoc` 필드 사용 가이드:
    - `summary`(필수), `description`(선택)
    - `responseSchema` + `responseExample`로 200 응답 예시와 스키마를 지정한다.
    - `successStatus`는 기본 200, 다른 코드면 문자열로 지정한다.
- 인증 스펙 노출: 사용자용/관리자용 JWT 보안 스키마는 `@SecurityRequirement(name = "userJWT")`, `@SecurityRequirement(name = "adminJWT")`를 컨트롤러/메타 어노테이션에 붙여 Swagger에 나타낸다.
- 에러 코드 문서: 도메인별 신규 ErrorCode를 추가할 때 `global/docs/config/ErrorCodeDocs.java`에 Markdown 표 항목을 추가해 Swagger Info.description에 반영한다.