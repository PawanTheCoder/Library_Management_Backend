# Multi-stage build for Spring Boot backend
# Stage 1: build with Maven
FROM maven:3.8.8-eclipse-temurin-17 AS build
WORKDIR /workspace

# Copy only what we need to leverage Docker layer caching
COPY pom.xml ./
COPY src ./src

RUN mvn -B -DskipTests package

# Stage 2: runtime image
FROM eclipse-temurin:17-jre-jammy
WORKDIR /app

# Copy the jar built in the previous stage
COPY --from=build /workspace/target/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
