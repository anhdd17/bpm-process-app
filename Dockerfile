# FROM harbor.lab.ncc.local/images-base/maven:3.8.7 AS builder
FROM maven:3.9.6-eclipse-temurin-17-alpine AS builder

WORKDIR /app

#UPDATE DOCKERFILE NEW
# Copy only pom.xml first
COPY pom.xml .
RUN mvn dependency:go-offline --no-transfer-progress

COPY . .
RUN mvn clean package -DskipTests --no-transfer-progress

# Use an official OpenJDK runtime as a parent image
FROM openjdk:17-jdk-slim

# Cài curl
RUN apt-get update && apt-get install -y curl && rm -rf /var/lib/apt/lists/*

# Set the working directory in the container
WORKDIR /app

# Copy the built JAR file into the container
COPY --from=builder /app/target/*.jar app.jar
# Expose the port that the application runs on
EXPOSE 8090

# Run the application
ENTRYPOINT ["java", "-jar", "app.jar"]
