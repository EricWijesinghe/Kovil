package com.kovil.integration.tosscashreceipt.internal;

import com.kovil.integration.toss.TossCredentials;
import com.kovil.integration.toss.TossProperties;
import com.kovil.taxinvoice.api.CashReceiptProvider;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Toss cash receipt adapter: POST /v1/cash-receipts (endpoint and field names from the public
 * reference, UNVERIFIED against a live key). Env-gated by kovil.cash-receipt.provider=toss.
 * Idempotency-Key is our row id, so a retry cannot issue a second receipt for the same row. Key
 * resolves per call from the control center, so an unset key is dormant rather than fatal.
 */
@Component
@ConditionalOnProperty(name = "kovil.cash-receipt.provider", havingValue = "toss")
class TossCashReceiptGateway implements CashReceiptProvider {

  private static final String IDEMPOTENCY_HEADER = "Idempotency-Key";
  private static final Map<String, String> TYPES =
      Map.of(
          "INCOME_DEDUCTION", "소득공제",
          "EXPENSE_PROOF", "지출증빙");

  private final RestClient client;
  private final TossCredentials credentials;

  TossCashReceiptGateway(TossProperties properties, TossCredentials credentials) {
    this.credentials = credentials;
    var factory = new SimpleClientHttpRequestFactory();
    factory.setConnectTimeout(3_000);
    factory.setReadTimeout(10_000);
    this.client =
        RestClient.builder().baseUrl(properties.baseUrl()).requestFactory(factory).build();
  }

  @Override
  public IssueResult issue(Command command) {
    String type = TYPES.get(command.purpose());
    if (type == null) {
      throw new IllegalArgumentException("unknown purpose " + command.purpose());
    }
    String authorization = authorization();
    Map<String, Object> body =
        Map.of(
            "orderId", command.orderId(),
            "orderName", command.orderName(),
            "amount", command.amountKrw(),
            "type", type,
            "customerIdentityNumber", command.identityNo());
    Map<?, ?> response =
        client
            .post()
            .uri("/v1/cash-receipts")
            .header(HttpHeaders.AUTHORIZATION, authorization)
            .header(IDEMPOTENCY_HEADER, command.orderId())
            .contentType(MediaType.APPLICATION_JSON)
            .body(body)
            .retrieve()
            .body(Map.class);
    if (response == null || response.get("receiptKey") == null) {
      throw new IllegalStateException("cash receipt response had no receiptKey");
    }
    return new IssueResult(
        String.valueOf(response.get("receiptKey")),
        response.get("receiptUrl") == null ? null : String.valueOf(response.get("receiptUrl")));
  }

  private String authorization() {
    if (!credentials.enabled()) {
      throw new IllegalStateException("Toss is disabled");
    }
    String key =
        credentials
            .secretKey()
            .orElseThrow(() -> new IllegalStateException("Toss is not configured"));
    String raw = key + ":";
    return "Basic " + Base64.getEncoder().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
  }
}
