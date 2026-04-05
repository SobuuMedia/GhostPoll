# Stage 1: build the fat JAR
FROM eclipse-temurin:17-jdk AS builder

WORKDIR /build

# Copy Gradle wrapper and config first for layer caching
COPY gradlew gradlew.bat ./
COPY gradle/ gradle/
COPY gradle.properties settings.gradle.kts build.gradle.kts ./

# Copy all module sources
COPY server/ server/
COPY shared/ shared/

# Make gradlew executable and build
RUN chmod +x gradlew && \
    ./gradlew :server:buildFatJar --no-daemon --stacktrace

# Stage 2: minimal runtime image
FROM eclipse-temurin:17-jre-alpine AS runner

# Create non-root user
RUN addgroup -S ghostpoll && adduser -S ghostpoll -G ghostpoll -u 1001

WORKDIR /app

# Copy fat JAR from builder
COPY --from=builder /build/server/build/libs/server-*-all.jar server.jar

# Data directory for SQLite (mounted as a volume in compose)
RUN mkdir -p /data && chown ghostpoll:ghostpoll /data

USER ghostpoll

EXPOSE 8081

HEALTHCHECK --interval=30s --timeout=5s --start-period=15s --retries=3 \
    CMD wget -qO- http://localhost:8081/health || exit 1

ENTRYPOINT ["java", "-jar", "/app/server.jar"]
