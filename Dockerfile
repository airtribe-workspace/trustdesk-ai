FROM gradle:8.14-jdk21 AS build
WORKDIR /workspace
COPY build.gradle settings.gradle gradle.properties ./
RUN gradle dependencies --no-daemon --quiet > /dev/null
COPY src ./src
RUN gradle bootJar --no-daemon

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --no-create-home trustdesk
COPY --from=build /workspace/build/libs/trustdesk-ai-1.0.0.jar app.jar
USER trustdesk
EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=3s --start-period=30s --retries=5 \
  CMD curl -fsS http://localhost:8080/actuator/health/readiness || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
