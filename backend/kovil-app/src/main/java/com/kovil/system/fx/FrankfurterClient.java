package com.kovil.system.fx;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Frankfurter (ECB reference rates, no key). Rates are units of each currency per 1 KRW. */
@Component
class FrankfurterClient {

  static final Duration TIMEOUT = Duration.ofSeconds(5);

  private final RestClient client;

  FrankfurterClient(
      @Value("${kovil.fx.frankfurter-base-url:https://api.frankfurter.dev/v1}") String baseUrl) {
    SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
    factory.setConnectTimeout(TIMEOUT);
    factory.setReadTimeout(TIMEOUT);
    this.client = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
  }

  Latest fetchKrwBase() {
    return client.get().uri("/latest?base=KRW").retrieve().body(Latest.class);
  }

  /** Response body of GET /latest; only the fields we read. */
  record Latest(LocalDate date, Map<String, BigDecimal> rates) {}
}
