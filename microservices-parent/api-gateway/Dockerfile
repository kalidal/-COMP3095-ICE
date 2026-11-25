# =============================================
# Dockerfile for Spring Boot Inventory Service (Multi-Module Gradle)
# =============================================

# Stage 1: Build stage
FROM eclipse-temurin:21-jdk AS build

# Set working directory
WORKDIR /app

# === Copy root-level Gradle files (build context = microservices-parent/) ===
COPY ./build.gradle.kts ./settings.gradle.kts ./
COPY ./gradlew ./gradlew.bat ./
COPY ./gradle ./gradle

# === Copy build descriptors for ALL modules (Gradle configures every module in
#     settings.gradle.kts at startup, even when only one module is being built) ===
COPY ./api-gateway/build.gradle.kts   ./api-gateway/build.gradle.kts
COPY ./inventory-service/build.gradle.kts   ./inventory-service/build.gradle.kts
COPY ./order-service/build.gradle.kts   ./order-service/build.gradle.kts
COPY ./product-service/build.gradle.kts ./product-service/build.gradle.kts

# === Copy source only for the module being built ===
COPY ./api-gateway/src ./api-gateway/src

# Give execute permission to Gradle wrapper
RUN chmod +x ./gradlew

# Build only the inventory-service module
RUN ./gradlew :api-gateway:clean :api-gateway:bootJar --no-daemon

# Stage 2: Runtime stage
FROM eclipse-temurin:21-jre

WORKDIR /app

# Copy the built JAR
COPY --from=build /app/api-gateway/build/libs/*.jar app.jar

EXPOSE 9000

ENTRYPOINT ["java", "-jar", "app.jar"]