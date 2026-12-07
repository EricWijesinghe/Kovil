package com.kovil.telecom.internal;

import java.net.URI;
import java.time.Clock;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.ObjectMapper;

/** Signed POST of one order to the partner. Carries order id and SKU only, no buyer identity. */
@Component
class HandoffClient {

  static final String TIMESTAMP_HEADER = "X-Kovil-Timestamp";
  static final String SIGNATURE_HEADER = "X-Kovil-Signature";
  private static final int CONNECT_MS = 3_000;
  private static final int READ_MS = 10_000;

  private final RestClient client;
  private final ObjectMapper json;
  private final Clock clock;

  HandoffClient(ObjectMapper json, Clock clock) {
    this.json = json;
    this.clock = clock;
    var factory = new SimpleClientHttpRequestFactory();
    factory.setConnectTimeout(CONNECT_MS);
    factory.setReadTimeout(READ_MS);
    this.client = RestClient.builder().requestFactory(factory).build();
  }

  /** Returns the partner's reference for the order; throws {@link HandoffException} otherwise. */
  String send(String url, String secret, UUID orderId, String sku, long priceKrw) {
    byte[] body =
        json.writeValueAsBytes(
            Map.of("orderId", orderId.toString(), "sku", sku, "priceKrw", priceKrw));
    long timestamp = clock.instant().getEpochSecond();
    try {
      HandoffReply reply =
          client
              .post()
              .uri(URI.create(url))
              .contentType(MediaType.APPLICATION_JSON)
              .header(TIMESTAMP_HEADER, String.valueOf(timestamp))
              .header(SIGNATURE_HEADER, PartnerSigner.sign(secret, timestamp, body))
              .body(body)
              .retrieve()
              .body(HandoffReply.class);
      if (reply == null || reply.partnerRef() == null || reply.partnerRef().isBlank()) {
        throw new HandoffException("partner returned no reference");
      }
      return reply.partnerRef();
    } catch (RestClientException e) {
      throw new HandoffException("partner unreachable: " + e.getClass().getSimpleName());
    }
  }

  record HandoffReply(String partnerRef) {}
}
