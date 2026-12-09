package com.kovil.payment.api;

import static com.kovil.payment.api.PaymentPermissions.FINANCE_REFUND_READ;

import com.kovil.payment.api.AdminRefundDtos.PaymentRefunds;
import com.kovil.payment.api.AdminRefundDtos.PgCancelCheck;
import com.kovil.payment.internal.PaymentRefundAdminService;
import com.kovil.shared.security.Actor;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Finance only: refund history of an order and cancellation certificate resend. */
@RestController
@RequestMapping("/v1/admin/refunds")
public class AdminRefundController {

  private static final String READ = "hasAuthority('" + FINANCE_REFUND_READ + "')";

  private final PaymentRefundAdminService service;

  AdminRefundController(PaymentRefundAdminService service) {
    this.service = service;
  }

  @GetMapping
  @PreAuthorize(READ)
  public List<PaymentRefunds> lookup(
      @RequestParam UUID orderId, @RequestParam(defaultValue = "false") boolean overseasOnly) {
    return service.lookup(orderId, overseasOnly);
  }

  /** Help request past 10 business days: reads the PG cancel record for an overseas card refund. */
  @PostMapping("/{paymentId}/help-check")
  @PreAuthorize(READ)
  public PgCancelCheck helpCheck(Authentication authentication, @PathVariable UUID paymentId) {
    return service.helpCheck(Actor.from(authentication), paymentId);
  }

  /** Accepted: the certificate is sent asynchronously by the notify module. */
  @PostMapping("/{paymentId}/resend-certificate")
  @ResponseStatus(HttpStatus.ACCEPTED)
  @PreAuthorize(READ)
  public void resendCertificate(Authentication authentication, @PathVariable UUID paymentId) {
    service.resendCertificate(Actor.from(authentication), paymentId);
  }
}
