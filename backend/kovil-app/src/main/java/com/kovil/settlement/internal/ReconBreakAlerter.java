package com.kovil.settlement.internal;

import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Ops alert for a recon break through an incoming webhook (Slack-style {@code text} payload;
 * ADR-027 route). Empty URL = log only. Delivery failure is logged without the URL, since the
 * webhook URL is a secret, and does not undo the OPEN recon_break row.
 */
@Component
class ReconBreakAlerter {

  private static final Logger LOG = LoggerFactory.getLogger(ReconBreakAlerter.class);
  private static final String HTTPS = "https://";

  private final String webhookUrl;
  private final RestClient http;

  ReconBreakAlerter(
      RestClient.Builder builder, @Value("${kovil.ops.alert-webhook-url:}") String webhookUrl) {
    if (!webhookUrl.isBlank() && !webhookUrl.startsWith(HTTPS)) {
      throw new IllegalArgumentException("kovil.ops.alert-webhook-url must be https");
    }
    this.webhookUrl = webhookUrl;
    this.http = builder.build();
  }

  void alert(String message) {
    if (webhookUrl.isBlank()) {
      LOG.warn("recon alert (no webhook configured): {}", message);
      return;
    }
    try {
      http.post()
          .uri(webhookUrl)
          .contentType(MediaType.APPLICATION_JSON)
          .body(Map.of("text", message))
          .retrieve()
          .toBodilessEntity();
    } catch (RestClientException e) {
      LOG.error("recon alert delivery failed: {}", e.getClass().getSimpleName());
    }
  }
}
