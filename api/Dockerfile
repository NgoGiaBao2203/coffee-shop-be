# Stage 1: Build stage
FROM maven:3.9-eclipse-temurin-21-alpine AS builder

WORKDIR /build

# Copy pom.xml and download dependencies
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copy project source
COPY src ./src

# Build the application
RUN mvn clean package -DskipTests -B

# Stage 2: Runtime stage
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Create non-root user for security
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

# Copy built JAR from builder stage
COPY --from=builder /build/target/api-0.0.1-SNAPSHOT.jar ./app.jar

# Change ownership of the app
RUN chown -R appuser:appgroup /app

# Switch to non-root user
USER appuser

# Expose application port
EXPOSE 8080

# Health check: /api/actuator/health needs a login, so check that Tomcat accepts connections
# (the port opens only after Flyway and the Spring context are ready)
HEALTHCHECK --interval=30s --timeout=5s --start-period=180s --retries=3 \
    CMD nc -z 127.0.0.1 8080 || exit 1

# Run the application with prod profile
# Required environment variables:
# - DB_HOST: Database host
# - DB_PORT: Database port
# - DB_NAME: Database name
# - DB_USERNAME: Database username
# - DB_PASSWORD: Database password
# - SUPABASE_STORAGE_BUCKET_NAME: S3 bucket name
# - SUPABASE_STORAGE_REGION: AWS region
# - SUPABASE_STORAGE_ENDPOINT: Supabase endpoint URL
# - SUPABASE_STORAGE_PUBLIC_URL: Public URL prefix of the stored images
# - SUPABASE_STORAGE_ACCESS_KEY: S3 access key
# - SUPABASE_STORAGE_SECRET_KEY: S3 secret key
# - CORS_ALLOWED_ORIGINS: Frontend addresses, comma-separated
# Optional: AI_BASE_URL, AI_API_KEY (the forecast refresh returns 503 without them)
ENTRYPOINT ["java", "-Dspring.profiles.active=prod", "-jar", "app.jar"]
