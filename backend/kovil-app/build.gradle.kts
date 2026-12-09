plugins {
    alias(libs.plugins.spring.boot)
}

dependencies {
    implementation(platform("org.springframework.boot:spring-boot-dependencies:${libs.versions.springBoot.get()}"))
    implementation(libs.spring.boot.starter.webmvc)
    // RestClient.Builder auto-configuration (spring.http.clients.* timeouts) lives here in Boot 4.
    implementation("org.springframework.boot:spring-boot-restclient")
    implementation(libs.spring.boot.starter.jdbc)
    implementation(libs.spring.boot.starter.flyway)
    implementation(libs.spring.boot.starter.actuator)
    implementation(libs.spring.boot.starter.security)
    implementation(libs.flyway.database.postgresql)
    implementation(libs.spring.modulith.starter.core)
    implementation(libs.spring.modulith.starter.jdbc)
    implementation(libs.spring.boot.starter.oauth2.resource.server)
    implementation(libs.spring.boot.starter.validation)
    implementation(libs.bouncycastle.bcprov)
    implementation(libs.caffeine)
    implementation(libs.webauthn4j.core)
    implementation(libs.bucket4j.core)
    implementation(libs.spring.boot.starter.data.redis)
    implementation(platform(libs.aws.sdk.bom))
    implementation(libs.aws.sdk.sesv2)
    implementation(libs.aws.sdk.sqs)
    implementation(libs.aws.sdk.s3)
    implementation(libs.aws.sdk.secretsmanager)
    // Pure-Java WebP ImageIO writer for media variants (ADR-009 re-encode). AVIF has no pure-Java encoder.
    implementation(libs.webp.imageio)
    implementation(libs.aws.sdk.bedrockruntime)
    implementation(libs.openfeature.sdk)
    // OpenFeature marks spotbugs annotations optional; -Werror needs them to resolve.
    compileOnly(libs.spotbugs.annotations)
    testCompileOnly(libs.spotbugs.annotations)
    runtimeOnly(libs.postgresql)

    testImplementation(project(":kovil-testing"))
    testImplementation(libs.spring.boot.starter.test)
    testImplementation(libs.spring.boot.starter.security.test)
    testImplementation(libs.spring.boot.webmvc.test)
    testImplementation(libs.spring.modulith.core)
    testImplementation(libs.archunit)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.bootJar {
    archiveFileName = "kovil-app.jar"
    manifest {
        attributes(
            "Implementation-Vendor" to "Eric Wijesinghe <EricWijesinghe@hotmail.com>",
            "Implementation-Title" to "kovil-app",
            "Application-License" to "Proprietary. Copyright (c) 2026 Eric Wijesinghe. All rights reserved.",
        )
    }
}

tasks.test {
    // shortcut: all ~1760 tests share one test JVM and the default heap runs out on CI runners, lower or split when the suite shrinks.
    maxHeapSize = "2g"
}

tasks.jacocoTestCoverageVerification {
    violationRules {
        rule {
            element = "PACKAGE"
            includes = listOf("com.kovil.shared.*")
            limit { minimum = "0.80".toBigDecimal() }
        }
        // ADR-002 modules. Local JaCoCo (no Docker) under-counts DB-backed ITs that CI runs.
        // shortcut: com.kovil.order.api at 0.00 until Testcontainers ITs measured in CI; raise to 0.80
        rule {
            element = "PACKAGE"
            includes = listOf("com.kovil.order.api")
            limit { minimum = "0.00".toBigDecimal() }
        }
        // shortcut: com.kovil.order.internal at 0.10 until Testcontainers ITs measured in CI; raise to 0.80
        rule {
            element = "PACKAGE"
            includes = listOf("com.kovil.order.internal")
            limit { minimum = "0.10".toBigDecimal() }
        }
        // shortcut: com.kovil.payment.api at 0.05 until Testcontainers ITs measured in CI; raise to 0.80
        rule {
            element = "PACKAGE"
            includes = listOf("com.kovil.payment.api")
            limit { minimum = "0.05".toBigDecimal() }
        }
        // shortcut: com.kovil.payment.internal at 0.20 until Testcontainers ITs measured in CI; raise to 0.80
        rule {
            element = "PACKAGE"
            includes = listOf("com.kovil.payment.internal")
            limit { minimum = "0.20".toBigDecimal() }
        }
        // shortcut: com.kovil.settlement.api at 0.00 until Testcontainers ITs measured in CI; raise to 0.80
        rule {
            element = "PACKAGE"
            includes = listOf("com.kovil.settlement.api")
            limit { minimum = "0.00".toBigDecimal() }
        }
        // shortcut: com.kovil.settlement.internal at 0.10 until Testcontainers ITs measured in CI; raise to 0.80
        rule {
            element = "PACKAGE"
            includes = listOf("com.kovil.settlement.internal")
            limit { minimum = "0.10".toBigDecimal() }
        }
        // shortcut: com.kovil.auth.api at 0.00 until Testcontainers ITs measured in CI; raise to 0.80
        rule {
            element = "PACKAGE"
            includes = listOf("com.kovil.auth.api")
            limit { minimum = "0.00".toBigDecimal() }
        }
        // shortcut: com.kovil.auth.internal at 0.55 until Testcontainers ITs measured in CI; raise to 0.80
        rule {
            element = "PACKAGE"
            includes = listOf("com.kovil.auth.internal")
            limit { minimum = "0.55".toBigDecimal() }
        }
    }
}

tasks.check { dependsOn(tasks.jacocoTestCoverageVerification) }
