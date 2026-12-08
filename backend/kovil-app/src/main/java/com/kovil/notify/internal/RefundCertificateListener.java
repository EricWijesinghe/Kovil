package com.kovil.notify.internal;

import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.payment.api.RefundCertificateRequested;
import java.util.Map;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Sends the cancellation certificate of an admin resend request (SERVICE notice, buyer only). */
@Component
class RefundCertificateListener {

  private final NotifyApi notify;

  RefundCertificateListener(NotifyApi notify) {
    this.notify = notify;
  }

  @EventListener
  void on(RefundCertificateRequested event) {
    notify.enqueue(
        event.buyerId(),
        NotifyCategory.SERVICE,
        TemplateKey.REFUND_CERTIFICATE,
        Map.of(
            "orderNo", event.orderId().toString(),
            "approvalNo", event.approvalNo(),
            "amount", String.valueOf(event.refundedKrw())));
  }
}
