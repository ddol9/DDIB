# =========================
# 1️⃣ Build stage
# =========================
FROM eclipse-temurin:21-jdk AS builder

WORKDIR /build

# ---- Gradle Wrapper & 설정 먼저 복사 (캐시 최적화)
COPY gradlew .
COPY gradle gradle
COPY build.gradle settings.gradle ./

RUN chmod +x gradlew
RUN ./gradlew dependencies || true

# ---- 소스 복사
COPY src src

# ---- 애플리케이션 빌드
RUN ./gradlew clean bootJar

# =========================
# 2️⃣ Runtime stage
# =========================
FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=builder /build/build/libs/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java","-jar","/app/app.jar"]
