# syntax=docker/dockerfile:1
# Multi-stage build. Base images are pinned by index digest (multi-arch: amd64 and arm64, so the image runs on Graviton).
# Refresh digests with Dependabot or `docker buildx imagetools inspect <image>:<tag>`.
# IMAGE_PREFIX points the base at the CI registry mirror (empty = Docker Hub).
ARG IMAGE_PREFIX=
FROM ${IMAGE_PREFIX}eclipse-temurin:21-jdk@sha256:c861c938f5ca89b5f2c22ac53d1dc270a1b029bace4fbccb6aa7966d569656d0 AS build
WORKDIR /src
COPY . .
# Gradle cache mount keeps dependency downloads out of the image layers.
RUN --mount=type=cache,target=/root/.gradle \
    chmod +x ./gradlew && ./gradlew --no-daemon :kovil-app:bootJar

# RDS CA bundle for sslmode=verify-full (DB connection, application-prod). Fetched at build, world-readable.
FROM ${IMAGE_PREFIX}eclipse-temurin:21-jdk@sha256:c861c938f5ca89b5f2c22ac53d1dc270a1b029bace4fbccb6aa7966d569656d0 AS rds-ca
ADD --chmod=0644 https://truststore.pki.rds.amazonaws.com/global/global-bundle.pem /ca/rds-global-bundle.pem

# Distroless: no shell, no package manager, non-root user. Health is probed by the ALB and ECS, not Docker HEALTHCHECK (no shell or curl here).
FROM gcr.io/distroless/java21-debian13:latest@sha256:e5ddc8b22604bf842e43e0e3cc6694da4c3440714749121f024e2ee1d1808539
WORKDIR /app
COPY --from=rds-ca --chmod=0644 /ca/rds-global-bundle.pem /etc/ssl/certs/rds-global-bundle.pem
COPY --from=build --chown=65532:65532 /src/kovil-app/build/libs/kovil-app.jar /app/kovil-app.jar
USER 65532:65532
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-XX:+ExitOnOutOfMemoryError", "-Djava.security.egd=file:/dev/urandom", "-jar", "/app/kovil-app.jar"]
