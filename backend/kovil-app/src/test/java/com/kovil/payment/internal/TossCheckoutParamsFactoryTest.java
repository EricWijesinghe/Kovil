package com.kovil.payment.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.payment.api.TossCheckoutParams;
import com.kovil.shared.web.ApiException;
import com.kovil.system.SettingsService;
import com.kovil.system.registry.ResolvedSetting;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.ObjectMapper;

class TossCheckoutParamsFactoryTest {

  private static final ObjectMapper JSON = new ObjectMapper();
  private static final UUID ORDER = UUID.fromString("0190a6e0-0000-7000-8000-000000000001");
  private static final String APP = "https://app.kovilstyle.com";
  private static final String API = "https://api.kovilstyle.com";
  private static final String KEY_SETTING = TossCheckoutParamsFactory.CLIENT_KEY_SETTING;

  private final SettingsService settings = mock(SettingsService.class);

  private TossCheckoutParamsFactory factoryWithKey(String clientKeyJson) throws Exception {
    when(settings.resolve(KEY_SETTING))
        .thenReturn(
            new ResolvedSetting(
                KEY_SETTING, JSON.readTree(clientKeyJson), ResolvedSetting.Source.DB));
    return new TossCheckoutParamsFactory(settings, APP, API);
  }

  @Test
  void buildsParamsWithServerAmountAndRedirectTargets() throws Exception {
    TossCheckoutParams params =
        factoryWithKey("\"test_ck_1\"").build(ORDER, 42L, 33_000L, "Linen shirt");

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
  void truncatesOrderNameToTossLimitByCodePoint() throws Exception {
    String name = "가".repeat(120);

    TossCheckoutParams params = factoryWithKey("\"test_ck_1\"").build(ORDER, 1L, 1_000L, name);

    assertThat(params.orderName()).hasSize(TossCheckoutParamsFactory.ORDER_NAME_MAX);
  }

  @Test
  void blankClientKeyIsDormantAndWritesNothing() throws Exception {
    TossCheckoutParamsFactory factory = factoryWithKey("\"   \"");

    assertThatThrownBy(() -> factory.build(ORDER, 1L, 1_000L, "x"))
        .isInstanceOfSatisfying(
            ApiException.class,
            e -> {
              assertThat(e.status()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
              assertThat(e.code()).isEqualTo(PaymentErrors.PAYMENTS_NOT_CONFIGURED);
            });
  }

  @Test
  void nullClientKeyIsDormant() throws Exception {
    TossCheckoutParamsFactory factory = factoryWithKey("null");

    assertThatThrownBy(() -> factory.build(ORDER, 1L, 1_000L, "x"))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void missingBaseUrlIsDormant() throws Exception {
    when(settings.resolve(KEY_SETTING))
        .thenReturn(
            new ResolvedSetting(
                KEY_SETTING, JSON.readTree("\"test_ck_1\""), ResolvedSetting.Source.DB));
    TossCheckoutParamsFactory factory = new TossCheckoutParamsFactory(settings, APP, " ");

    assertThatThrownBy(() -> factory.build(ORDER, 1L, 1_000L, "x"))
        .isInstanceOf(ApiException.class);
  }
}
