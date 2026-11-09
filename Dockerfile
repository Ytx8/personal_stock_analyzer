# ==========================================
# Stage 1: Build the backend distribution
# ==========================================
FROM eclipse-temurin:21-jdk-alpine AS builder

WORKDIR /app

# Install bash and dos2unix for script compatibility in Alpine
RUN apk add --no-cache bash dos2unix

# Copy gradle wrapper & build configuration
COPY gradlew gradlew.bat gradle.properties build.gradle.kts settings.gradle.kts ./
COPY gradle ./gradle

# Fix line endings and permissions on gradlew
RUN dos2unix gradlew && chmod +x gradlew

# Copy backend subproject
COPY backend ./backend

# Enforce single in-process JVM execution with 512MB heap limit for Render builder
ENV GRADLE_OPTS="-Dorg.gradle.jvmargs=-Xmx512m -XX:MaxMetaspaceSize=256m -Dkotlin.compiler.execution.strategy=in-process"

# Build runtime distribution
RUN ./gradlew :backend:installDist --no-daemon -x test --stacktrace --no-parallel

# ==========================================
# Stage 2: Minimal secure runtime container
# ==========================================
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Install bash for the Gradle application runner script
RUN apk add --no-cache bash

# Non-root user for security
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

# Copy built distribution from builder
COPY --from=builder /app/backend/build/install/backend ./

# Fix permissions
RUN chown -R appuser:appgroup /app

USER appuser

# Render dynamically sets $PORT (default fallback 10000)
ENV PORT=10000
EXPOSE 10000

# Healthcheck for Render zero-downtime deploys
HEALTHCHECK --interval=30s --timeout=5s --start-period=15s --retries=3 \
  CMD wget --no-verbose --tries=1 --spider http://localhost:${PORT}/health || exit 1

# Execute the application
ENTRYPOINT ["bin/backend"]
