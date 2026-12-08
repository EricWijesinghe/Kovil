package com.kovil.boot;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.testing.PostgresIntegrationTest;
import com.nimbusds.jose.jwk.Curve;
import com.nimbusds.jose.jwk.gen.ECKeyGenerator;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.SecureRandom;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;

/**
 * Boots the whole application on Testcontainers (PostgreSQL, Valkey, ElasticMQ) under one profile
 * and checks that the context starts and /actuator/health is UP. Every secret is a fake generated
 * for the run. Subclasses pick the profile and need Docker (CI).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
abstract class BootSmokeSupport extends PostgresIntegrationTest {

  private static final int SQS_PORT = 9324;
  private static final String QUEUE = "kovil-smoke-notify";

  // Valkey is started for parity with compose; the app has no Valkey client yet.
  private static final GenericContainer<?> VALKEY =
      new GenericContainer<>("valkey/valkey:8-alpine").withExposedPorts(6379);
  private static final GenericContainer<?> ELASTICMQ =
      new GenericContainer<>("softwaremill/elasticmq-native:1.6.12").withExposedPorts(SQS_PORT);

  static {
    VALKEY.start();
    ELASTICMQ.start();
  }

  @Value("${local.server.port}")
  private int port;

  @Autowired private Environment env;

  @DynamicPropertySource
  static void properties(DynamicPropertyRegistry registry) {
    String sqs = "http://" + ELASTICMQ.getHost() + ":" + ELASTICMQ.getMappedPort(SQS_PORT);
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", POSTGRES::getUsername);
    registry.add("spring.datasource.password", POSTGRES::getPassword);
    // Fake values for the variables the profiles require at startup.
    registry.add("DATABASE_URL", POSTGRES::getJdbcUrl);
    registry.add("DATABASE_USER", POSTGRES::getUsername);
    registry.add("DATABASE_PASSWORD", POSTGRES::getPassword);
    registry.add("KOVIL_DATA_KEY", BootSmokeSupport::randomKey);
    registry.add("KOVIL_BLIND_INDEX_KEY", BootSmokeSupport::randomKey);
    registry.add("KOVIL_JWT_JWK", BootSmokeSupport::signingJwk);
    registry.add("JUSO_BASE_URL", () -> "https://juso.invalid");
    registry.add("JUSO_CONFM_KEY", () -> "smoke-key");
    registry.add("TURNSTILE_SECRET_KEY", () -> "smoke-turnstile-secret");
    registry.add("NOTIFY_EVENTS_QUEUE_URL", () -> sqs + "/000000000000/" + QUEUE);
    registry.add("kovil.events.sqs.endpoint", () -> sqs);
    registry.add("kovil.events.sqs.queues.notify", () -> sqs + "/000000000000/" + QUEUE);
  }

  @Test
  void contextStartsAndHealthIsUp() throws Exception {
    HttpRequest request =
        HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/actuator/health")).build();
    HttpResponse<String> response =
        HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.body()).contains("\"status\":\"UP\"");
  }

  /** No profile may turn duplicate bean names into silent overrides. */
  @Test
  void beanDefinitionOverridingStaysOff() {
    assertThat(env.getProperty("spring.main.allow-bean-definition-overriding"))
        .isNotEqualTo("true");
  }

  private static String randomKey() {
    byte[] key = new byte[32];
    new SecureRandom().nextBytes(key);
    return Base64.getEncoder().encodeToString(key);
  }

  private static String signingJwk() {
    try {
      return new ECKeyGenerator(Curve.P_256).keyID("smoke").generate().toJSONString();
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }
}
