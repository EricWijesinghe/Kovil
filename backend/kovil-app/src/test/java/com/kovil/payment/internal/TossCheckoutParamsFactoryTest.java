package com.kovil.payment.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.payment.api.TossCheckoutParams;
import com.kovil.shared.web.ApiException;
import com.kovil.system.SettingsService;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class TossCheckoutParamsFactoryTest {

  private static final UUID ORDER = UUID.fromString("0190a6e0-0000-7000-8000-000000000001");
  private static final String APP = "https://app.kovilstyle.com";
  private static final String API = "https://api.kovilstyle.com";
  private static final String KEY_SETTING = TossCheckoutParamsFactory.CLIENT_KEY_SETTING;

  private final SettingsService settings = mock(SettingsService.class);

  private TossCheckoutParamsFactory factoryWithKey(String clientKey) {
    when(settings.resolveText(KEY_SETTING)).thenReturn(clientKey);
    return new TossCheckoutParamsFactory(settings, APP, API);
  }

  @Test
  void buildsParamsWithServerAmountAndRedirectTargets() {
    TossCheckoutParams params =
        factoryWithKey("test_ck_1").build(ORDER, 42L, 33_000L, "Linen shirt");

    assertThat(params)
        .isEqualTo(
            new TossCheckoutParams(
                "test_ck_1",
                ORDER,
                33_000L,
                "Linen shirt",
                APP + "/checkout/success",
                API + "/v1/payments/fail",
                TossCheckoutParamsFactory.customerKey(42L)));
  }

  @Test
  void customerKeyIsStablePerBuyerAndOpaque() {
    assertThat(TossCheckoutParamsFactory.customerKey(42L))
        .isEqualTo(TossCheckoutParamsFactory.customerKey(42L))
        .isNotEqualTo(TossCheckoutParamsFactory.customerKey(43L))
        .hasSize(36);
  }

  @Test
  void truncatesOrderNameToTossLimitByCodePoint() {
    String name = "가".repeat(120);

    TossCheckoutParams params = factoryWithKey("test_ck_1").build(ORDER, 1L, 1_000L, name);

    assertThat(params.orderName()).hasSize(TossCheckoutParamsFactory.ORDER_NAME_MAX);
  }

  @Test
  void blankClientKeyIsDormantAndWritesNothing() {
    TossCheckoutParamsFactory factory = factoryWithKey("   ");

    assertThatThrownBy(() -> factory.build(ORDER, 1L, 1_000L, "x"))
        .isInstanceOfSatisfying(
            ApiException.class,
            e -> {
              assertThat(e.status()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
              assertThat(e.code()).isEqualTo(PaymentErrors.PAYMENTS_NOT_CONFIGURED);
            });
  }

  @Test
  void nonStringClientKeyIsDormant() {
    TossCheckoutParamsFactory factory = factoryWithKey("");

    assertThatThrownBy(() -> factory.build(ORDER, 1L, 1_000L, "x"))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void missingBaseUrlIsDormant() {
    when(settings.resolveText(KEY_SETTING)).thenReturn("test_ck_1");
    TossCheckoutParamsFactory factory = new TossCheckoutParamsFactory(settings, APP, " ");

    assertThatThrownBy(() -> factory.build(ORDER, 1L, 1_000L, "x"))
        .isInstanceOf(ApiException.class);
  }
}
