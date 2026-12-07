package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class HibpBreachedPasswordCheckerTest {

  // SHA-1("password") = 5BAA61E4C9B93F3F0682250B6CF8331B7EE68FD8
  private static final String BREACHED_SUFFIX = "1E4C9B93F3F0682250B6CF8331B7EE68FD8";
  private static final String RANGE_BODY =
      "0018A45C4D1DEF81644B54AB7F969B88D65:1\r\n"
          + BREACHED_SUFFIX
          + ":3861493\r\n"
          + "00D4F6E8FA6EECAD2A3AA415EEC418D38EC:0\r\n";

  private HttpServer server;
  private final List<String> paddingHeaders = new ArrayList<>();
  private int status = 200;
  private final SimpleMeterRegistry meters = new SimpleMeterRegistry();

  @BeforeEach
  void start() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/range/",
        exchange -> {
          paddingHeaders.add(exchange.getRequestHeaders().getFirst("Add-Padding"));
          byte[] body = RANGE_BODY.getBytes(StandardCharsets.UTF_8);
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
  void breachedPasswordIsRejectedAndPaddingRequested() {
    HibpBreachedPasswordChecker checker = checker();

    assertThat(checker.isBreached("password")).isTrue();
    assertThat(paddingHeaders).containsExactly("true");
  }

  @Test
  void unknownPasswordIsAllowed() {
    assertThat(checker().isBreached("correct-horse-battery-staple")).isFalse();
  }

  @Test
  void paddingEntryWithZeroCountIsNotABreach() {
    String suffixOfPadding = "00D4F6E8FA6EECAD2A3AA415EEC418D38EC";

    assertThat(HibpBreachedPasswordChecker.parseRange(RANGE_BODY))
        .doesNotContain(suffixOfPadding)
        .contains(BREACHED_SUFFIX);
  }

  @Test
  void hibpOutageAllowsPasswordCountsAndIsNotCached() {
    status = 503;
    HibpBreachedPasswordChecker checker = checker();

    assertThat(checker.isBreached("password")).isFalse();
    assertThat(meters.counter(HibpBreachedPasswordChecker.OUTAGE_METRIC).count()).isEqualTo(1.0);
    status = 200;
    assertThat(checker.isBreached("password")).isTrue();
  }

  @Test
  void unreachableHibpAllowsPassword() {
    HibpBreachedPasswordChecker checker =
        new HibpBreachedPasswordChecker("http://127.0.0.1:1", meters);

    assertThat(checker.isBreached("password")).isFalse();
    assertThat(meters.counter(HibpBreachedPasswordChecker.OUTAGE_METRIC).count()).isEqualTo(1.0);
  }

  @Test
  void secondLookupOfSamePrefixUsesCache() {
    HibpBreachedPasswordChecker checker = checker();

    checker.isBreached("password");
    checker.isBreached("password");

    assertThat(paddingHeaders).hasSize(1);
  }

  private HibpBreachedPasswordChecker checker() {
    return new HibpBreachedPasswordChecker(
        "http://127.0.0.1:" + server.getAddress().getPort(), meters);
  }
}
