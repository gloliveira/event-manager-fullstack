# syntax=docker/dockerfile:1

# ===== Stage 1: build com Maven =====
FROM maven:3.9-eclipse-temurin-21-alpine AS build
WORKDIR /app

# Camada de dependencias cacheada enquanto o pom.xml nao mudar
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -q package -DskipTests

# ===== Stage 2: runtime minimo (JRE Alpine) =====
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN addgroup -S spring && adduser -S spring -G spring
COPY --from=build --chown=spring:spring /app/target/event-manager-api.jar app.jar
USER spring:spring

ENV JAVA_OPTS="-XX:MaxRAMPercentage=75.0 -XX:+ExitOnOutOfMemoryError"
EXPOSE 8080

HEALTHCHECK --interval=10s --timeout=5s --start-period=60s --retries=5 \
  CMD wget -qO- http://localhost:8080/actuator/health | grep -q '"status":"UP"' || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
