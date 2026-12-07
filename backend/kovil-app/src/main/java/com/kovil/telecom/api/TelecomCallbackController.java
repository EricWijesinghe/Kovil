package com.kovil.telecom.api;

import com.kovil.telecom.internal.CallbackService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Partner status callbacks. Unauthenticated by design: the HMAC signature is the only credential.
 */
@RestController
@RequestMapping("/v1/telecom/partner-callbacks")
public class TelecomCallbackController {

  static final String TIMESTAMP_HEADER = "X-Kovil-Timestamp";
  static final String SIGNATURE_HEADER = "X-Kovil-Signature";

  private final CallbackService callbacks;

  public TelecomCallbackController(CallbackService callbacks) {
    this.callbacks = callbacks;
  }

  @PostMapping("/{partnerCode}")
  @PreAuthorize("permitAll()")
  public ResponseEntity<Void> receive(
      @PathVariable String partnerCode,
      @RequestBody byte[] rawBody,
      @RequestHeader(name = TIMESTAMP_HEADER, required = false) String timestamp,
      @RequestHeader(name = SIGNATURE_HEADER, required = false) String signature) {
    callbacks.apply(partnerCode, rawBody, timestamp, signature);
    return ResponseEntity.ok().build();
  }
}
