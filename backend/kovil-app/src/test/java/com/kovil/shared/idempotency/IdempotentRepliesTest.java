package com.kovil.shared.idempotency;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import tools.jackson.databind.ObjectMapper;

class IdempotentRepliesTest {

  private final ObjectMapper json = new ObjectMapper();

  @Test
  void storedCapturesStatusAndSerialisedPayload() {
    StoredResponse stored =
        IdempotentReplies.stored(json, HttpStatus.CREATED, Map.of("orderId", "o-1"));

    assertThat(stored.status()).isEqualTo(201);
    assertThat(stored.bodyJson()).isEqualTo("{\"orderId\":\"o-1\"}");
  }

  @Test
  void replayReturnsStoredStatusJsonContentTypeAndBodyVerbatim() {
    ResponseEntity<String> response =
        IdempotentReplies.replay(new StoredResponse(201, "{\"orderId\":\"o-1\"}"));

    assertThat(response.getStatusCode().value()).isEqualTo(201);
    assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_JSON);
    assertThat(response.getBody()).isEqualTo("{\"orderId\":\"o-1\"}");
  }
}
