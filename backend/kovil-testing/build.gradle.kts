dependencies {
    // Spring Boot BOM pins Testcontainers; no dependency-management plugin needed.
    api(platform("org.springframework.boot:spring-boot-dependencies:${libs.versions.springBoot.get()}"))
    api(libs.testcontainers.postgresql)
}
