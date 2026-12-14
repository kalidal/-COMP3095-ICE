# ======================================================================
# Dockerfile for Product Service - Spring Boot (Multi-Module Gradle)
# ======================================================================

#Stage 1: Build Stage
FROM eclipse-temurin:21-jdk AS build

#Set working directory
WORKDIR /app

#Copy root-level Gradle files (build context = microservices-parent/)
COPY ./build.gradle.kts ./settings.gradle.kts ./
COPY ./gradlew ./gradlew.bat ./
COPY ./gradle ./gradle

#Copy product-service module files
COPY ./product-service/build.gradle.kts ./product-service/build.gradle.kts
COPY ./order-service/build.gradle.kts ./order-service/build.gradle.kts
COPY ./inventory-service/build.gradle.kts ./inventory-service/build.gradle.kts
COPY ./api-gateway/build.gradle.kts   ./api-gateway/build.gradle.kts

COPY ./product-service/src ./product-service/src

#Give execute permission to Gradle wrapper
RUN chmod +x ./gradlew

#Build only the product-service module
RUN ./gradlew :product-service:clean :product-service:bootJar --no-daemon


#Stage 2: Package or Runtime
FROM eclipse-temurin:21-jre

WORKDIR /app

#Copy the built JAR
COPY --from=build /app/product-service/build/libs/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java","-jar","app.jar"]
