package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.integration.FakeIntegrationCredentials;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.ObjectMapper;

class CloudflareTurnstileVerifierTest {

  private HttpServer server;
  private final List<String> forms = new ArrayList<>();
  private String reply = "{\"success\":true}";
  private int status = 200;

  @BeforeEach
  void start() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/siteverify",
        exchange -> {
          forms.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
          byte[] body = reply.getBytes(StandardCharsets.UTF_8);
          exchange.sendResponseHeaders(status, body.length);
          try (OutputStream out = exchange.getResponseBody()) {
            out.write(body);
          }
        });
    server.start();
  }

  @AfterEach
  void stop() {
    server.stop(0);
  }

  @Test
  void acceptsSuccessAndSendsSecretTokenAndIp() {
    verifier("s3cret").verify("tok en", "203.0.113.9");

    assertThat(forms)
        .singleElement()
        .satisfies(
            f -> {
              assertThat(f).contains("secret=s3cret", "response=tok+en", "remoteip=203.0.113.9");
            });
  }

  @Test
  void rejectsFailedChallengeWith403() {
    reply = "{\"success\":false,\"error-codes\":[\"invalid-input-response\"]}";

    assertRejected(() -> verifier("s3cret").verify("bad", "203.0.113.9"));
  }

  @Test
  void failsClosedOnServerError() {
    status = 500;

    assertRejected(() -> verifier("s3cret").verify("tok", null));
  }

  @Test
  void failsClosedOnMalformedBody() {
    reply = "not-json";

    assertRejected(() -> verifier("s3cret").verify("tok", null));
  }

  @Test
  void blankTokenRejectedWithoutCallingCloudflare() {
    assertRejected(() -> verifier("s3cret").verify("  ", null));
    assertThat(forms).isEmpty();
  }

  @Test
  void startsWithoutAnySecretButRejectsUntilOneIsEntered() {
    CloudflareTurnstileVerifier verifier = verifier("");

    assertRejected(() -> verifier.verify("tok", null));
    assertThat(forms).isEmpty();
    assertThat(verifier.configured()).isFalse();
    assertThat(verifier.probe().ok()).isFalse();
  }

  @Test
  void consoleSecretWinsOverEnvAndAppliesWithoutRestart() {
    CloudflareTurnstileVerifier verifier = verifier("env-secret");
    credentials.secret(CloudflareTurnstileVerifier.SECRET_KEY, "console-secret");

    verifier.verify("tok", null);

    assertThat(forms)
        .singleElement()
        .satisfies(f -> assertThat(f).contains("secret=console-secret"));
  }

  @Test
  void probePassesWhenOnlyTheDummyResponseIsRejected() {
    reply = "{\"success\":false,\"error-codes\":[\"invalid-input-response\"]}";

    assertThat(verifier("s3cret").probe().ok()).isTrue();
  }

  @Test
  void probeFailsOnABadSecret() {
    reply = "{\"success\":false,\"error-codes\":[\"invalid-input-secret\"]}";

    assertThat(verifier("s3cret").probe().message()).isEqualTo("credentials rejected");
  }

  private final FakeIntegrationCredentials credentials = new FakeIntegrationCredentials();

  private CloudflareTurnstileVerifier verifier(String secret) {
    String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/siteverify";
    return new CloudflareTurnstileVerifier(
        secret, url, "site-key", new ObjectMapper(), credentials);
  }

  private static void assertRejected(Runnable call) {
    assertThatThrownBy(call::run)
        .isInstanceOfSatisfying(
            ApiException.class,
            e -> {
              assertThat(e.status()).isEqualTo(HttpStatus.FORBIDDEN);
              assertThat(e.code()).isEqualTo(ErrorCode.TURNSTILE_FAILED);
            });
  }
}
