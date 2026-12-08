package com.kovil.integration.juso.internal;

import com.kovil.address.api.AddressDtos.CandidateView;
import com.kovil.address.api.AddressLang;
import com.kovil.address.api.AddressSearchPort;
import com.kovil.address.api.AddressSearchUnavailableException;
import com.kovil.system.api.IntegrationCredentials;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;

/**
 * juso.go.kr over HTTPS, behind {@link AddressSearchPort}. Connect and read timeouts, bounded
 * exponential backoff, and one breaker per process. The confmKey travels in the query string, so
 * nothing here logs URIs or chains transport exceptions.
 */
@Component
class JusoHttpAdapter implements AddressSearchPort {

  private static final String KO_PATH = "/addrlink/addrLinkApi.do";
  private static final String EN_PATH = "/addrlink/addrEngApi.do";
  private static final int BREAKER_THRESHOLD = 5;
  private static final Duration BREAKER_OPEN_FOR = Duration.ofSeconds(30);
  private static final int HTTP_OK = 200;
  private static final String VENDOR = "juso";
  private static final String CONFM_KEY = "integrations.juso.confm_key";

  private final JusoProperties props;
  private final IntegrationCredentials credentials;
  private final HttpClient http;
  private final CircuitBreaker breaker;

  JusoHttpAdapter(JusoProperties props, IntegrationCredentials credentials, Clock clock) {
    this.props = props;
    this.credentials = credentials;
    this.http = HttpClient.newBuilder().connectTimeout(props.connectTimeout()).build();
    this.breaker = new CircuitBreaker(BREAKER_THRESHOLD, BREAKER_OPEN_FOR, clock);
  }

  @Override
  public List<CandidateView> search(AddressLang lang, String keyword, int page, int pageSize) {
    String confmKey = confmKey().orElseThrow(AddressSearchUnavailableException::new);
    List<JusoAddress> hits =
        breaker.call(() -> withRetry(() -> fetch(confmKey, lang, keyword, page, pageSize)));
    return hits.stream().map(JusoHttpAdapter::toView).toList();
  }

  /** One unretried lookup for Test connection. Returns false on any failure. */
  boolean ping(String keyword) {
    return confmKey()
        .map(
            key -> {
              try {
                fetch(key, AddressLang.KO, keyword, 1, 1);
                return true;
              } catch (AddressSearchUnavailableException e) {
                return false;
              }
            })
        .orElse(false);
  }

  /** Control-center key first, env second. Empty when disabled or unset. */
  Optional<String> confmKey() {
    if (!credentials.enabled(VENDOR)) {
      return Optional.empty();
    }
    return credentials
        .secret(CONFM_KEY)
        .or(() -> Optional.ofNullable(props.confmKey()).filter(k -> !k.isBlank()));
  }

  private static CandidateView toView(JusoAddress a) {
    return new CandidateView(a.roadAddress(), a.jibunAddress(), a.zipCode(), a.admCode());
  }

  private List<JusoAddress> withRetry(Supplier<List<JusoAddress>> attempt) {
    for (int n = 1; ; n++) {
      try {
        return attempt.get();
      } catch (AddressSearchUnavailableException e) {
        if (n >= props.maxAttempts()) {
          throw e;
        }
        sleep(props.backoff().multipliedBy(1L << (n - 1)));
      }
    }
  }

  private List<JusoAddress> fetch(
      String confmKey, AddressLang lang, String keyword, int page, int pageSize) {
    HttpRequest request =
        HttpRequest.newBuilder(uri(confmKey, lang, keyword, page, pageSize))
            .timeout(props.readTimeout())
            .header("Accept", "application/json")
            .GET()
            .build();
    try {
      HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
      if (response.statusCode() != HTTP_OK) {
        throw new AddressSearchUnavailableException();
      }
      return JusoResponseParser.parse(response.body());
    } catch (IOException e) {
      throw new AddressSearchUnavailableException();
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new AddressSearchUnavailableException();
    }
  }

  private URI uri(String confmKey, AddressLang lang, String keyword, int page, int pageSize) {
    String path = lang == AddressLang.EN ? EN_PATH : KO_PATH;
    String query =
        "confmKey="
            + encode(confmKey)
            + "&currentPage="
            + page
            + "&countPerPage="
            + pageSize
            + "&keyword="
            + encode(keyword)
            + "&resultType=json";
    return URI.create(props.baseUrl() + path + "?" + query);
  }

  private static String encode(String value) {
    return URLEncoder.encode(value, StandardCharsets.UTF_8);
  }

  private static void sleep(Duration pause) {
    try {
      Thread.sleep(pause);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new AddressSearchUnavailableException();
    }
  }
}
