package com.kovil.integration.tosspayout.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.integration.toss.TossProperties;
import com.kovil.settlement.api.SettlementSource.SoldLine;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

class TossSettlementSourceTest {

  private static final LocalDate DAY = LocalDate.of(2026, 12, 6);
  private static final String KEY = "test_sk_abc";

  private HttpServer server;
  private final List<String> queries = new ArrayList<>();
  private final List<String> authHeaders = new ArrayList<>();
  private final List<String> bodies = new ArrayList<>();

  @BeforeEach
  void start() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/",
        exchange -> {
          queries.add(exchange.getRequestURI().getQuery());
          authHeaders.add(exchange.getRequestHeaders().getFirst("Authorization"));
          String body = bodies.isEmpty() ? "[]" : bodies.remove(0);
          byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
          exchange.sendResponseHeaders(200, bytes.length);
          try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
          }
        });
    server.start();
  }

  @AfterEach
  void stop() {
    server.stop(0);
  }

  @Test
  void mapsSettlementItemsWithBasicAuthAndSoldDateFilter() {
    bodies.add(
        "[{\"paymentKey\":\"pk1\",\"amount\":10000},{\"paymentKey\":\"pk2\",\"amount\":4000}]");

    Optional<List<SoldLine>> lines = source(KEY).soldOn(DAY);

    assertThat(lines).contains(List.of(new SoldLine("pk1", 10_000L), new SoldLine("pk2", 4_000L)));
    assertThat(queries)
        .containsExactly(
            "startDate=2026-12-06&endDate=2026-12-06&dateType=soldDate&page=1&size=1000");
    String expectedAuth =
        "Basic " + Base64.getEncoder().encodeToString((KEY + ":").getBytes(StandardCharsets.UTF_8));
    assertThat(authHeaders).containsExactly(expectedAuth);
  }

  @Test
  void fetchesNextPageWhenAFullPageComesBack() {
    bodies.add(page("a", 1_000));
    bodies.add("[{\"paymentKey\":\"last\",\"amount\":7}]");

    List<SoldLine> lines = source(KEY).soldOn(DAY).orElseThrow();

    assertThat(lines).hasSize(1_001);
    assertThat(lines.get(1_000)).isEqualTo(new SoldLine("last", 7L));
    assertThat(queries).hasSize(2);
    assertThat(queries.get(1)).contains("page=2");
  }

  @Test
  void blankSecretKeyFailsClosedWithoutCallingToss() {
    TossSettlementSource source = source("");

    assertThatThrownBy(() -> source.soldOn(DAY))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("secret key");
    assertThat(queries).isEmpty();
  }

  @Test
  void nonArrayResponseFailsClosed() {
    bodies.add("{\"code\":\"UNKNOWN\"}");

    assertThatThrownBy(() -> source(KEY).soldOn(DAY))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("not an array");
  }

  private TossSettlementSource source(String secret) {
    String url = "http://127.0.0.1:" + server.getAddress().getPort();
    TossProperties props = new TossProperties(url, secret, null, null, null);
    return new TossSettlementSource(props, new ObjectMapper());
  }

  private static String page(String prefix, int count) {
    StringBuilder sb = new StringBuilder("[");
    for (int i = 0; i < count; i++) {
      if (i > 0) {
        sb.append(',');
      }
      sb.append("{\"paymentKey\":\"").append(prefix).append(i).append("\",\"amount\":1}");
    }
    return sb.append(']').toString();
  }
}
