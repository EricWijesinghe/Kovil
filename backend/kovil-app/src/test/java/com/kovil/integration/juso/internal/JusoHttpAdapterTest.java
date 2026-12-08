package com.kovil.integration.juso.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.address.api.AddressDtos.CandidateView;
import com.kovil.address.api.AddressLang;
import com.kovil.address.api.AddressSearchUnavailableException;
import com.kovil.integration.FakeIntegrationCredentials;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JusoHttpAdapterTest {

  private static final String OK_BODY =
      "{\"results\":{\"common\":{\"errorCode\":\"0\"},\"juso\":[{\"roadAddr\":\"r\",\"jibunAddr\":\"j\",\"zipNo\":\"06200\",\"admCd\":\"1\"}]}}";

  private HttpServer server;
  private final List<String> queries = new ArrayList<>();
  private final List<Integer> statuses = new ArrayList<>();

  @BeforeEach
  void start() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/",
        exchange -> {
          queries.add(exchange.getRequestURI().toString());
          int status = statuses.isEmpty() ? 200 : statuses.remove(0);
          byte[] body = (status == 200 ? OK_BODY : "oops").getBytes(StandardCharsets.UTF_8);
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
  void retriesServerErrorThenSucceeds() {
    statuses.add(500);
    JusoHttpAdapter adapter = adapter(3);

    List<CandidateView> out = adapter.search(AddressLang.KO, "테헤란", 1, 10);

    assertThat(out).hasSize(1);
    assertThat(queries).hasSize(2);
  }

  @Test
  void usesEnglishPathForEnglishLang() {
    JusoHttpAdapter adapter = adapter(1);

    adapter.search(AddressLang.EN, "teheran", 1, 10);

    assertThat(queries.get(0)).startsWith("/addrlink/addrEngApi.do?confmKey=test-key");
  }

  @Test
  void givesUpAfterMaxAttemptsWithoutLeakingTheKey() {
    statuses.add(500);
    statuses.add(500);
    JusoHttpAdapter adapter = adapter(2);

    assertThatThrownBy(() -> adapter.search(AddressLang.KO, "x", 1, 10))
        .isInstanceOf(AddressSearchUnavailableException.class)
        .satisfies(e -> assertThat(e.getMessage()).doesNotContain("test-key"));
    assertThat(queries).hasSize(2);
  }

  private JusoHttpAdapter adapter(int maxAttempts) {
    String base = "http://127.0.0.1:" + server.getAddress().getPort();
    JusoProperties props =
        new JusoProperties(
            base,
            "test-key",
            Duration.ofSeconds(2),
            Duration.ofSeconds(5),
            maxAttempts,
            Duration.ofMillis(1));
    return new JusoHttpAdapter(props, new FakeIntegrationCredentials(), Clock.systemUTC());
  }
}
