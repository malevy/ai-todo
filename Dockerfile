# Multi-stage build for Spring Boot application
# Stage 1: Build the application
FROM gradle:8.14.3-jdk21-alpine AS builder

# Set working directory
WORKDIR /app

# Copy gradle files first for better layer caching
COPY build.gradle settings.gradle gradlew ./
COPY gradle ./gradle

# Download dependencies (this layer will be cached if dependencies don't change)
RUN gradle dependencies --no-daemon || true

# Copy source code
COPY src ./src

# Build the application (clean build with tests)
RUN gradle clean build test --no-daemon

# Stage 2: Create the runtime image
FROM eclipse-temurin:21-jre-alpine

# Install dumb-init for proper signal handling
RUN apk add --no-cache dumb-init

# Build arguments for user in UID:GID format (e.g., 1000:1000)
ARG CURRENT_USER=1000:1000

# Set working directory
WORKDIR /app

# Copy the JAR from the builder stage
COPY --from=builder /app/build/libs/*.jar app.jar

# Extract UID and GID from CURRENT_USER
RUN USER_ID=$(echo ${CURRENT_USER} | cut -d: -f1) && \
    GROUP_ID=$(echo ${CURRENT_USER} | cut -d: -f2) && \
    # Create group with specific GID
    addgroup -g ${GROUP_ID} appgroup && \
    # Create user with specific UID
    adduser -u ${USER_ID} -G appgroup -S -D appuser && \
    # Set ownership
    chown -R ${USER_ID}:${GROUP_ID} /app

# Switch to non-root user
USER appuser

# Expose the application port
EXPOSE 8080

# Health check (using a basic endpoint check)
# Note: For a proper health check, consider adding Spring Boot Actuator
HEALTHCHECK --interval=30s --timeout=3s --start-period=40s --retries=3 \
  CMD wget --no-verbose --tries=1 --spider http://localhost:8080/api/v1/todos || exit 1

# Use dumb-init to handle signals properly
ENTRYPOINT ["/usr/bin/dumb-init", "--"]

# Run the application with JVM optimizations
CMD ["java", \
     "-XX:+UseContainerSupport", \
     "-XX:MaxRAMPercentage=75.0", \
     "-XX:+ExitOnOutOfMemoryError", \
     "-Djava.security.egd=file:/dev/./urandom", \
     "-jar", \
     "app.jar"]
