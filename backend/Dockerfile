# syntax=docker/dockerfile:1
# Bước 1: build file .jar bằng JDK 25 + Maven wrapper
FROM eclipse-temurin:25-jdk AS build
WORKDIR /src
COPY mvnw pom.xml ./
COPY .mvn .mvn
# cache ~/.m2 giữa các lần build: đổi code không phải tải lại thư viện
RUN --mount=type=cache,target=/root/.m2 chmod +x mvnw && ./mvnw -q -B dependency:go-offline
COPY src src
# application.properties không chứa secret; giá trị thật truyền qua biến môi trường từ be/.env
RUN --mount=type=cache,target=/root/.m2 ./mvnw -q -B package -DskipTests

# Bước 2: image chạy, chỉ có JRE + file .jar
FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /src/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
