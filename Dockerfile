# Стадия сборки
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn clean package -DskipTests -B

# Стадия выполнения
FROM eclipse-temurin:17-jre
WORKDIR /app

# Использовать UID 1001 или любой другой свободный
RUN useradd -m -u 1001 verifyflow && \
    mkdir -p /app/storage /app/logs && \
    chown -R verifyflow:verifyflow /app

COPY --from=build --chown=verifyflow:verifyflow /build/target/verifyflow.jar app.jar

USER verifyflow

VOLUME ["/app/storage", "/app/logs"]
EXPOSE 8080

ENV SPRING_PROFILES_ACTIVE=docker
ENV STORAGE_PATH=/app/storage

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
