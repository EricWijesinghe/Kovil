package com.kovil.notify.internal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.settlement.api.CommissionChanged;
import com.kovil.settlement.api.PaymentFeeChanged;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;

class FeeChangeNotificationsTest {

  private static final Instant EFFECTIVE = Instant.parse("2027-01-08T00:00:00Z");

  private final NotifyApi notify = mock(NotifyApi.class);
  private final JdbcClient jdbc = mock(JdbcClient.class, RETURNS_DEEP_STUBS);
  private final FeeChangeNotifications listener = new FeeChangeNotifications(notify, jdbc);

  @Test
  void categoryChangeNoticesOnlySellersWithLiveProductsInIt() {
    when(jdbc.sql(anyString()).param(eq("category"), any()).query(Long.class).list())
        .thenReturn(List.of(55L, 56L));

    listener.onCommissionChanged(new CommissionChanged(9L, 1500, EFFECTIVE));

    verify(notify)
        .enqueue(
            55L,
            NotifyCategory.SERVICE,
            TemplateKey.COMMISSION_CHANGED,
            Map.of("rate", "15.0", "effectiveFrom", EFFECTIVE.toString()));
    verify(notify)
        .enqueue(
            56L,
            NotifyCategory.SERVICE,
            TemplateKey.COMMISSION_CHANGED,
            Map.of("rate", "15.0", "effectiveFrom", EFFECTIVE.toString()));
  }

  @Test
  void defaultRateChangeNoticesEverySellerWithLiveProducts() {
    when(jdbc.sql(anyString()).query(Long.class).list()).thenReturn(List.of(7L));

    listener.onCommissionChanged(new CommissionChanged(null, 1000, EFFECTIVE));

    verify(notify)
        .enqueue(
            7L,
            NotifyCategory.SERVICE,
            TemplateKey.COMMISSION_CHANGED,
            Map.of("rate", "10.0", "effectiveFrom", EFFECTIVE.toString()));
  }

  @Test
  void paymentFeeChangeNoticesEverySellerWithLiveProducts() {
    when(jdbc.sql(anyString()).query(Long.class).list()).thenReturn(List.of(7L));

    listener.onPaymentFeeChanged(new PaymentFeeChanged("CARD", 330, EFFECTIVE));

    verify(notify)
        .enqueue(
            7L,
            NotifyCategory.SERVICE,
            TemplateKey.PAYMENT_FEE_CHANGED,
            Map.of("method", "CARD", "rate", "3.3", "effectiveFrom", EFFECTIVE.toString()));
  }
}
