package com.kovil.catalog.internal;

import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Purges cached product pages on the web app. Env-gated: without a URL and secret it logs a skip,
 * and pages still expire by revalidate=300 (ADR-007 ISR bound).
 */
@Component
class WebRevalidator {

  private static final Logger LOG = LoggerFactory.getLogger(WebRevalidator.class);
  static final String SECRET_HEADER = "x-revalidate-secret";

  private final RestClient client;
  private final String baseUrl;
  private final String secret;

  WebRevalidator(
      RestClient.Builder builder,
      @Value("${kovil.web.revalidate.url:}") String baseUrl,
      @Value("${kovil.web.revalidate.secret:}") String secret) {
    this.client = builder.build();
    this.baseUrl = baseUrl.strip();
    this.secret = secret.strip();
  }

  boolean configured() {
    return !baseUrl.isEmpty() && !secret.isEmpty();
  }

  void revalidateProduct(UUID productId) {
    if (!configured()) {
      LOG.info("ISR purge skipped for product {}: kovil.web.revalidate not configured", productId);
      return;
    }
    client
        .post()
        .uri(baseUrl + "/api/revalidate")
        .header(SECRET_HEADER, secret)
        .contentType(MediaType.APPLICATION_JSON)
        .body(Map.of("productId", productId.toString()))
        .retrieve()
        .toBodilessEntity();
  }
}
