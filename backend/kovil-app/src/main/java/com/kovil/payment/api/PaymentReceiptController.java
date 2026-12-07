package com.kovil.payment.api;

import com.kovil.shared.security.Actor;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Buyer receipt links (카드전표, 현금영수증) of their own order. Foreign order ids are 404. */
@RestController
@RequestMapping("/v1/orders/{orderId}/receipts")
public class PaymentReceiptController {

  private final PaymentApi payments;

  public PaymentReceiptController(PaymentApi payments) {
    this.payments = payments;
  }

  @GetMapping
  @PreAuthorize("hasAuthority('" + PaymentPermissions.RECEIPT_READ + "')")
  public List<PaymentReceipt> list(
      Authentication authentication, @PathVariable("orderId") UUID orderId) {
    return payments.receiptsForOrder(Actor.from(authentication).userId(), orderId);
  }
}
