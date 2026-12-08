package com.kovil.integration.tosspayout.internal;

import com.kovil.integration.toss.TossProperties;
import com.kovil.settlement.api.SettlementSource;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Toss GET /v1/settlements (정산 조회) by sale date, paged. Uses the payment secret key. Response is a
 * JSON array of Settlement objects; item fields used here (paymentKey, amount) come from the docs.
 * Fail closed: no secret key means a thrown error, not an empty report.
 */
@Component
@ConditionalOnProperty(name = "kovil.payout.provider", havingValue = "toss")
class TossSettlementSource implements SettlementSource {

  static final int PAGE_SIZE = 1000;

  private final TossProperties properties;
  private final ObjectMapper json;
  private final RestClient client;

  TossSettlementSource(TossProperties properties, ObjectMapper json) {
    this.properties = properties;
    this.json = json;
    var factory = new SimpleClientHttpRequestFactory();
    factory.setConnectTimeout(3_000);
    factory.setReadTimeout(10_000);
    this.client =
        RestClient.builder().baseUrl(properties.baseUrl()).requestFactory(factory).build();
  }

  @Override
  public Optional<List<SoldLine>> soldOn(LocalDate day) {
    if (properties.secretKey().isBlank()) {
      throw new IllegalStateException("toss secret key not configured for settlement");
    }
    List<SoldLine> lines = new ArrayList<>();
    for (int page = 1; ; page++) {
      JsonNode items = fetchPage(day, page);
      items.forEach(item -> lines.add(line(item)));
      if (items.size() < PAGE_SIZE) {
        return Optional.of(lines);
      }
    }
  }

  private JsonNode fetchPage(LocalDate day, int page) {
    String raw =
        client
            .get()
            .uri(
                "/v1/settlements?startDate={d}&endDate={d}&dateType=soldDate&page={p}&size={s}",
                day.toString(),
                day.toString(),
                page,
                PAGE_SIZE)
            .header(HttpHeaders.AUTHORIZATION, basicAuth())
            .retrieve()
            .body(String.class);
    JsonNode items = json.readTree(raw);
    if (!items.isArray()) {
      throw new IllegalStateException("toss settlement response is not an array");
    }
    return items;
  }

  private static SoldLine line(JsonNode item) {
    return new SoldLine(item.path("paymentKey").asString(), item.path("amount").asLong());
  }

  private String basicAuth() {
    String token = properties.secretKey() + ":";
    return "Basic " + Base64.getEncoder().encodeToString(token.getBytes(StandardCharsets.UTF_8));
  }
}
