# ─────────────────────────────────────────────
# Stage 1: Build
# ─────────────────────────────────────────────
FROM eclipse-temurin:21-jdk-alpine AS builder
WORKDIR /app

# Copy Maven wrapper and POM first to leverage Docker layer caching.
# Dependencies are only re-downloaded when pom.xml changes.
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw dependency:go-offline -q

# Copy source and build the layered JAR
COPY src ./src
RUN ./mvnw package -DskipTests -q

# Extract layered JAR for optimal Docker caching on re-deploys
RUN java -Djarmode=layertools -jar target/*.jar extract

# ─────────────────────────────────────────────
# Stage 2: Runtime (minimal JRE image)
# ─────────────────────────────────────────────
FROM eclipse-temurin:21-jre-alpine AS runtime

# Security: run as non-root user
RUN addgroup -S devsync && adduser -S devsync -G devsync
USER devsync

WORKDIR /app

# Copy layered JAR slices (ordered by change frequency for cache efficiency)
COPY --from=builder /app/dependencies/ ./
COPY --from=builder /app/spring-boot-loader/ ./
COPY --from=builder /app/snapshot-dependencies/ ./
COPY --from=builder /app/application/ ./

# JVM tuning for containers:
# - G1GC: best for latency-sensitive apps
# - MaxRAMPercentage: use 75% of container memory
# - urandom: faster SecureRandom (safe for non-key purposes)
ENTRYPOINT ["java", \
  "-XX:+UseG1GC", \
  "-XX:MaxRAMPercentage=75.0", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "org.springframework.boot.loader.launch.JarLauncher"]

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
  CMD wget -qO- http://localhost:8080/actuator/health || exit 1
