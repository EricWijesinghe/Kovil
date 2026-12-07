package com.kovil.payment.api;

import com.kovil.payment.internal.TossWebhookService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Unauthenticated by design: the signature check is the only gate (03 §10.7). */
@RestController
@RequestMapping("/v1/webhooks")
public class TossWebhookController {

  static final String SIGNATURE_HEADER = "tosspayments-webhook-signature";

  private final TossWebhookService webhooks;

  TossWebhookController(TossWebhookService webhooks) {
    this.webhooks = webhooks;
  }

  @PostMapping("/toss")
  @PreAuthorize("permitAll()")
  public ResponseEntity<Void> receive(
      @RequestBody byte[] rawBody,
      @RequestHeader(name = SIGNATURE_HEADER, required = false) String signature) {
    webhooks.receive(rawBody, signature);
    return ResponseEntity.ok().build();
  }
}
