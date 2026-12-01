# syntax=docker/dockerfile:1

# ---- Build ----
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /workspace
COPY mvnw ./
COPY .mvn .mvn
COPY pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -ntp dependency:go-offline
COPY src src
RUN ./mvnw -B -ntp package -DskipTests

# ---- Run ----
FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S agileflow && adduser -S agileflow -G agileflow
WORKDIR /app
COPY --from=build /workspace/target/agileflow-gateway.jar app.jar
USER agileflow
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"
HEALTHCHECK --interval=10s --timeout=3s --start-period=30s --retries=6 \
  CMD wget -qO- http://localhost:8080/actuator/health/readiness | grep -q '"UP"' || exit 1
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
