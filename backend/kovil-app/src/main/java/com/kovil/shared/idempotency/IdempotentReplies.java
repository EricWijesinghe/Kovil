package com.kovil.shared.idempotency;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import tools.jackson.databind.ObjectMapper;

/**
 * Encodes and replays idempotent responses; kept out of controllers so they expose only endpoints.
 */
public final class IdempotentReplies {

  private IdempotentReplies() {}

  public static StoredResponse stored(ObjectMapper json, HttpStatus status, Object payload) {
    return new StoredResponse(status.value(), json.writeValueAsString(payload));
  }

  public static ResponseEntity<String> replay(StoredResponse response) {
    return ResponseEntity.status(response.status())
        .contentType(MediaType.APPLICATION_JSON)
        .body(response.bodyJson());
  }
}
