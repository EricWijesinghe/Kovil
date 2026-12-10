package com.kovil.payment.api;

import com.kovil.payment.api.AdminRefundDtos.PaymentRefunds;
import com.kovil.payment.internal.PaymentRefundAdminService;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Payments and refunds of one order for the staff order detail. Read only, and open to staff who
 * can read orders; the refund resend and finance lookups stay on the finance-only controllers.
 */
@RestController
@RequestMapping("/v1/admin/orders")
public class AdminOrderPaymentController {

  /**
   * Mirrors order:read (OrderPermissions.ORDER_READ); kept literal so payment does not depend on
   * order.
   */
  private static final String ORDER_READ = "hasAuthority('order:read')";

  private final PaymentRefundAdminService service;

  AdminOrderPaymentController(PaymentRefundAdminService service) {
    this.service = service;
  }

  @GetMapping("/{orderId}/payments")
  @PreAuthorize(ORDER_READ)
  public List<PaymentRefunds> payments(@PathVariable UUID orderId) {
    return service.lookup(orderId, false);
  }
}
