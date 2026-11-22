# ============================================================================
# Multi-stage Dockerfile for BBMP Digital Suggestion Box
# ============================================================================

# --- Stage 1: Build ---
FROM maven:3.9.6-eclipse-temurin-17-alpine AS builder
WORKDIR /build

# Cache maven dependencies
COPY backend/pom.xml .
RUN mvn dependency:go-offline -B

# Copy backend source
COPY backend/src ./src

# Bundle frontend assets directly into the JAR's static resources classpath
COPY frontend ./src/main/resources/static

# Build production/demo executable fat JAR
RUN mvn clean package -DskipTests

# --- Stage 2: Production Runtime ---
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# Install curl for health checks
RUN apk add --no-cache curl

# Security: Run as non-root user
RUN addgroup -S appgroup && adduser -S appuser -G appgroup
RUN mkdir -p /app/uploads && chown -R appuser:appgroup /app

USER appuser

# Copy built artifact from builder stage
COPY --from=builder --chown=appuser:appgroup /build/target/digital-suggestion-box-1.0.0.jar app.jar

# Expose standard web port
ENV PORT=8080
ENV SPRING_PROFILES_ACTIVE=demo
EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=20s --retries=3 \
  CMD curl -f http://localhost:8080/ || exit 1

ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
