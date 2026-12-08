package com.kovil.payment.api;

import static com.kovil.payment.api.PaymentPermissions.FINANCE_PAYMENT_READ;
import static com.kovil.payment.api.PaymentPermissions.FINANCE_PAYMENT_REFUND;

import com.kovil.payment.api.AdminPaymentDtos.ExceptionRefundBody;
import com.kovil.payment.api.AdminPaymentDtos.PaymentExceptionRow;
import com.kovil.payment.api.AdminPaymentDtos.VirtualAccountRow;
import com.kovil.payment.internal.PaymentExceptionService;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.StepUpVerifier;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Finance only: virtual-account deposit status and the payment exception queue. */
@RestController
@RequestMapping("/v1/admin/payments")
public class AdminPaymentController {

  private static final String READ = "hasAuthority('" + FINANCE_PAYMENT_READ + "')";
  private static final String REFUND = "hasAuthority('" + FINANCE_PAYMENT_REFUND + "')";

  private final PaymentExceptionService service;

  AdminPaymentController(PaymentExceptionService service) {
    this.service = service;
  }

  @GetMapping("/virtual-accounts")
  @PreAuthorize(READ)
  public List<VirtualAccountRow> virtualAccounts(
      @RequestParam(defaultValue = "WAITING_FOR_DEPOSIT") String status) {
    return service.virtualAccounts(status);
  }

  @GetMapping("/exceptions")
  @PreAuthorize(READ)
  public List<PaymentExceptionRow> exceptions(@RequestParam(defaultValue = "OPEN") String status) {
    return service.exceptions(status);
  }

  /** Accepted: the refund settles asynchronously at the PG. Needs a fresh step-up token. */
  @PostMapping("/exceptions/{id}/refund")
  @ResponseStatus(HttpStatus.ACCEPTED)
  @PreAuthorize(REFUND)
  public void refund(
      Authentication authentication,
      @PathVariable UUID id,
      @RequestHeader(value = StepUpVerifier.HEADER, required = false) String stepUpToken,
      @RequestBody ExceptionRefundBody body) {
    service.refund(Actor.from(authentication), id, body, stepUpToken);
  }
}
