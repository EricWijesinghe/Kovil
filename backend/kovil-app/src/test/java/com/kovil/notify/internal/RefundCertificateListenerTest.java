package com.kovil.notify.internal;

import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.payment.api.RefundCertificateRequested;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RefundCertificateListenerTest {

  @Test
  void sendsCertificateAsServiceNoticeToBuyer() {
    NotifyApi notify = mock(NotifyApi.class);
    UUID order = UUID.fromString("0190a000-0000-7000-8000-000000000002");

    new RefundCertificateListener(notify)
        .on(new RefundCertificateRequested(42L, order, 20_000, "AP-123"));

    verify(notify)
        .enqueue(
            eq(42L),
            eq(NotifyCategory.SERVICE),
            eq(TemplateKey.REFUND_CERTIFICATE),
            anyMap());
  }
}
