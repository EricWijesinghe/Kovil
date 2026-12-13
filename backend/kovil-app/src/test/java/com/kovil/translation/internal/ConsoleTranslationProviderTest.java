package com.kovil.translation.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.integration.FakeIntegrationCredentials;
import com.kovil.system.api.IntegrationProbe.ProbeResult;
import com.kovil.translation.api.TranslationProviderException;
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
import tools.jackson.databind.ObjectMapper;

class ConsoleTranslationProviderTest {

  private static final String KEY = ConsoleTranslationProvider.API_KEY;
  private static final String PROVIDER = ConsoleTranslationProvider.PROVIDER;

  private HttpServer server;
  private final List<String> requests = new ArrayList<>();
  private String reply = "{}";
  private int status = 200;
  private final FakeIntegrationCredentials credentials = new FakeIntegrationCredentials();

  @BeforeEach
  void start() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/",
        exchange -> {
          String auth = exchange.getRequestHeaders().getFirst("Authorization");
          String goog = exchange.getRequestHeaders().getFirst("X-Goog-Api-Key");
          requests.add(
              exchange.getRequestMethod()
                  + " "
                  + exchange.getRequestURI()
                  + " auth="
                  + auth
                  + " goog="
                  + goog
                  + " body="
                  + new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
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
  void dormantUntilTheConsoleNamesAVendorAndAKey() {
    assertThat(provider().enabled()).isFalse();
    credentials.text(PROVIDER, "deepl");
    assertThat(provider().enabled()).isFalse();
    credentials.secret(KEY, "k");
    assertThat(provider().enabled()).isTrue();
    credentials.disable("translation");
    assertThat(provider().enabled()).isFalse();
  }

  @Test
  void deeplKeepsPlaceholdersAndUsesTheAuthHeader() {
    credentials.text(PROVIDER, "deepl").secret(KEY, "deepl-key");
    reply = "{\"translations\":[{\"text\":\"오늘 <k>[[P0]]</k> 발송 &amp; 포장\"}]}";

    String out = provider().translate("Ship [[P0]] today & wrap", "ko");

    assertThat(out).isEqualTo("오늘 [[P0]] 발송 & 포장");
    assertThat(requests)
        .singleElement()
        .satisfies(
            r ->
                assertThat(r)
                    .contains("POST /v2/translate", "auth=DeepL-Auth-Key deepl-key")
                    .contains("\"target_lang\":\"KO\"", "<k>[[P0]]</k>", "&amp;")
                    .contains("\"ignore_tags\":[\"k\"]"));
  }

  @Test
  void googleSendsTheKeyAsAQueryParameterAndUnescapesHtml() {
    credentials.text(PROVIDER, "google").secret(KEY, "g-key");
    reply =
        "{\"data\":{\"translations\":[{\"translatedText\":"
            + "\"오늘 <span translate=\\\"no\\\">[[P0]]</span> &#39;발송&#39;\"}]}}";

    String out = provider().translate("Ship [[P0]] 'today'", "zh-Hans");

    assertThat(out).isEqualTo("오늘 [[P0]] '발송'");
    assertThat(requests.get(0))
        .contains("POST /language/translate/v2 ", "goog=g-key", "\"target\":\"zh-CN\"")
        .doesNotContain("key=g-key");
  }

  @Test
  void vendorErrorsBecomeProviderExceptions() {
    credentials.text(PROVIDER, "deepl").secret(KEY, "k");
    status = 456;

    assertThatThrownBy(() -> provider().translate("x", "ko"))
        .isInstanceOf(TranslationProviderException.class)
        .hasMessageNotContaining("k");
  }

  @Test
  void deeplRefusesLocalesItDoesNotSupport() {
    credentials.text(PROVIDER, "deepl").secret(KEY, "k");

    assertThatThrownBy(() -> provider().translate("x", "si"))
        .isInstanceOf(TranslationProviderException.class);
    assertThat(requests).isEmpty();
  }

  @Test
  void probeCallsTheUsageEndpointAndMapsAuthFailures() {
    credentials.text(PROVIDER, "deepl").secret(KEY, "k");
    reply = "{\"character_count\":1}";
    assertThat(provider().probe()).isEqualTo(ProbeResult.passed());
    assertThat(requests.get(0)).startsWith("GET /v2/usage");

    status = 403;
    assertThat(provider().probe()).isEqualTo(ProbeResult.rejected());
  }

  @Test
  void freeDeeplKeysUseTheFreeHost() {
    assertThat(ConsoleTranslationProvider.deeplHost("abc:fx", null))
        .isEqualTo("https://api-free.deepl.com");
    assertThat(ConsoleTranslationProvider.deeplHost("abc", null))
        .isEqualTo("https://api.deepl.com");
  }

  private ConsoleTranslationProvider provider() {
    String base = "http://127.0.0.1:" + server.getAddress().getPort();
    return new ConsoleTranslationProvider(credentials, new ObjectMapper(), base, base);
  }
}
