package com.kovil.payment.internal;

import com.kovil.payment.api.TossCheckoutParams;
import com.kovil.shared.web.ApiException;
import com.kovil.system.SettingsService;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * Toss SDK params for a placed order. The client key is the same public setting /v1/config/public
 * serves. No key or no base URL means Toss is dormant: refused before any row is written.
 */
@Component
class TossCheckoutParamsFactory {

  static final String CLIENT_KEY_SETTING = "integrations.toss.client_key";
  static final int ORDER_NAME_MAX = 100;
  private static final String SUCCESS_PATH = "/checkout/success";
  private static final String FAIL_PATH = "/v1/payments/fail";
  private static final String CUSTOMER_KEY_NAMESPACE = "kovil:toss-customer:";

  private final SettingsService settings;
  private final String appBaseUrl;
  private final String apiBaseUrl;

  TossCheckoutParamsFactory(
      SettingsService settings,
      @Value("${kovil.checkout.app-base-url}") String appBaseUrl,
      @Value("${kovil.checkout.api-base-url}") String apiBaseUrl) {
    this.settings = settings;
    this.appBaseUrl = appBaseUrl.strip();
    this.apiBaseUrl = apiBaseUrl.strip();
  }

  /** Amount is the server total, never a client figure. */
  TossCheckoutParams build(UUID orderId, long buyerId, long amountKrw, String orderName) {
    String clientKey = clientKey();
    if (clientKey.isEmpty() || appBaseUrl.isEmpty() || apiBaseUrl.isEmpty()) {
      throw new ApiException(
          HttpStatus.SERVICE_UNAVAILABLE,
          PaymentErrors.PAYMENTS_NOT_CONFIGURED,
          "payments are being set up");
    }
    return new TossCheckoutParams(
        clientKey,
        orderId,
        amountKrw,
        truncate(orderName),
        appBaseUrl + SUCCESS_PATH,
        apiBaseUrl + FAIL_PATH,
        customerKey(buyerId));
  }

  private String clientKey() {
    JsonNode value = settings.resolve(CLIENT_KEY_SETTING).value();
    return value.isString() ? value.asString().strip() : "";
  }

  /** Stable per buyer, derived from the internal id only: no personal data leaves the server. */
  static String customerKey(long buyerId) {
    byte[] seed = (CUSTOMER_KEY_NAMESPACE + buyerId).getBytes(StandardCharsets.UTF_8);
    return UUID.nameUUIDFromBytes(seed).toString();
  }

  static String truncate(String name) {
    return name.codePoints()
        .limit(ORDER_NAME_MAX)
        .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
        .toString();
  }
}
