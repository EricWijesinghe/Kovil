# Multi-stage build. Both base images are multi-arch (amd64 and arm64), so the image runs on Graviton.
FROM eclipse-temurin:25-jdk AS build
WORKDIR /src
COPY . .
RUN chmod +x ./gradlew && ./gradlew --no-daemon :kovil-app:bootJar

# Distroless: no shell, no package manager, non-root user.
FROM gcr.io/distroless/java21-debian12:nonroot
WORKDIR /app
COPY --from=build /src/kovil-app/build/libs/kovil-app.jar /app/kovil-app.jar
USER 65532:65532
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-XX:+ExitOnOutOfMemoryError", "-Djava.security.egd=file:/dev/urandom", "-jar", "/app/kovil-app.jar"]
