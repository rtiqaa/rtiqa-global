# Stage 1: Build the application
FROM gradle:8.10.2-jdk21 AS builder
USER root
WORKDIR /app

# Copy the deploy/ktor-starter project files
COPY deploy/ktor-starter/settings.gradle.kts ./
COPY deploy/ktor-starter/build.gradle.kts ./
COPY deploy/ktor-starter/src ./src

# Build the application
RUN gradle installDist -x test --no-daemon

# Stage 2: Create the runtime image
FROM eclipse-temurin:21-jre AS runtime
WORKDIR /app

# Create a non-root user
RUN useradd -m appuser && chown -R appuser /app
USER appuser

# Copy the installed application
COPY --from=builder /app/build/install/ktor-starter ./

# Cloud Run provides the PORT environment variable
# ApplicationKt prefers PORT over KTOR_PORT
ENTRYPOINT ["./bin/ktor-starter"]
