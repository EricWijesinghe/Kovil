package com.kovil.payment.api;

import com.kovil.payment.api.PaymentDtos.ConfirmRequest;
import com.kovil.payment.internal.PaymentConfirmService;
import com.kovil.payment.internal.PaymentReconciler;
import com.kovil.shared.idempotency.IdempotencyOutcome;
import com.kovil.shared.idempotency.IdempotencyService;
import com.kovil.shared.security.Actor;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.ObjectMapper;

@RestController
@RequestMapping("/v1/payments")
public class PaymentController {

  private static final String IDEMPOTENCY_HEADER = "Idempotency-Key";
  private static final String REPLAYED_HEADER = "Idempotent-Replayed";
  private static final String DEFAULT_FAIL_CODE = "PAY_PROCESS_CANCELED";

  private final PaymentConfirmService confirmService;
  private final PaymentReconciler reconciler;
  private final IdempotencyService idempotency;
  private final ObjectMapper json;
  private final String failRedirect;

  PaymentController(
      PaymentConfirmService confirmService,
      PaymentReconciler reconciler,
      IdempotencyService idempotency,
      ObjectMapper json,
      @Value("${kovil.checkout.fail-redirect:/checkout/fail}") String failRedirect) {
    this.confirmService = confirmService;
    this.reconciler = reconciler;
    this.idempotency = idempotency;
    this.json = json;
    this.failRedirect = failRedirect;
  }

  @PostMapping("/confirm")
  @PreAuthorize("hasAuthority('" + PaymentPermissions.CONFIRM + "')")
  public ResponseEntity<String> confirm(
      Authentication authentication,
      @RequestHeader(IDEMPOTENCY_HEADER) String key,
      @Valid @RequestBody ConfirmRequest body) {
    Actor actor = Actor.from(authentication);
    IdempotencyOutcome outcome =
        idempotency.run(
            actor.userId(),
            "POST /v1/payments/confirm",
            key,
            json.writeValueAsString(body),
            () -> confirmService.confirmAsStored(actor.userId(), body));
    ResponseEntity.BodyBuilder response =
        ResponseEntity.status(outcome.response().status()).contentType(MediaType.APPLICATION_JSON);
    if (outcome.replayed()) {
      response.header(REPLAYED_HEADER, "true");
    }
    return response.body(outcome.response().bodyJson());
  }

  @GetMapping("/fail")
  @PreAuthorize("permitAll()")
  public ResponseEntity<Void> fail(
      @RequestParam UUID orderId, @RequestParam(required = false) String code) {
    String failCode = code == null || code.isBlank() ? DEFAULT_FAIL_CODE : code;
    reconciler.reconcileOrder(orderId, failCode);
    URI location =
        UriComponentsBuilder.fromUriString(failRedirect)
            .queryParam("orderId", orderId)
            .queryParam("code", failCode)
            .encode()
            .build()
            .toUri();
    return ResponseEntity.status(HttpStatus.FOUND)
        .header(HttpHeaders.LOCATION, location.toString())
        .build();
  }
}
