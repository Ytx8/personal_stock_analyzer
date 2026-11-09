# ==========================================
# Stage 1: Build the backend distribution
# ==========================================
FROM eclipse-temurin:21-jdk-alpine AS builder

WORKDIR /app

# Copy gradle wrapper & configuration
COPY gradlew gradlew.bat ./
COPY gradle ./gradle
COPY build.gradle.kts settings.gradle.kts ./

# Copy backend subproject
COPY backend ./backend

# Make gradlew executable and build runtime distribution
RUN chmod +x gradlew && ./gradlew :backend:installDist --no-daemon -x test

# ==========================================
# Stage 2: Minimal secure runtime container
# ==========================================
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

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
