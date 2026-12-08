package com.kovil.integration.tosspayout.internal;

import com.kovil.settlement.api.PayoutGateway;
import com.kovil.system.api.IntegrationCredentials;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Base64;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Toss 지급대행 v2 adapter. POST /v2/payouts carries up to 100 items in one JWE body; GET
 * /v2/payouts/{id} is the status poll. Keys resolve per call from the control center, env fallback
 * second; refuses every call unless both are set. Field names of the item and response are
 * UNVERIFIED (docs give field names only in prose).
 */
@Component
@ConditionalOnProperty(name = "kovil.payout.provider", havingValue = "toss")
class TossPayoutGateway implements PayoutGateway {

  private static final String SECURITY_MODE_HEADER = "TossPayments-api-security-mode";
  private static final String IDEMPOTENCY_HEADER = "Idempotency-Key";
  private static final String VENDOR = "toss";
  private static final String PAYOUT_SECRET_KEY = "integrations.toss.payout_secret_key";
  private static final String PAYOUT_SECURITY_KEY = "integrations.toss.payout_security_key";
  private static final Set<String> SENT_STATUSES =
      Set.of("REQUESTED", "APPROVAL_PENDING", "IN_PROGRESS", "COMPLETED");
  private static final Set<String> FAILED_STATUSES =
      Set.of("FAILED", "REJECTED", "APPROVAL_REJECTED", "APPROVAL_EXPIRED", "CANCELED", "DELETED");

  private final TossPayoutProperties properties;
  private final IntegrationCredentials credentials;
  private final ObjectMapper json;
  private final Clock clock;
  private final RestClient client;

  TossPayoutGateway(
      TossPayoutProperties properties,
      IntegrationCredentials credentials,
      ObjectMapper json,
      Clock clock) {
    this.properties = properties;
    this.credentials = credentials;
    this.json = json;
    this.clock = clock;
    var factory = new SimpleClientHttpRequestFactory();
    factory.setConnectTimeout(3_000);
    factory.setReadTimeout(10_000);
    this.client =
        RestClient.builder().baseUrl(properties.baseUrl()).requestFactory(factory).build();
  }

  /**
   * One request per payout, keyed by the payout id. The id is persisted before dispatch and never
   * changes, so a re-send of the same payout reuses the provider key. Batch-key semantics are not
   * verified against the Toss contract (see DEPLOY-notes), so batching is not used.
   */
  @Override
  public Submission submit(Command command) {
    ObjectNode body = json.createObjectNode();
    ArrayNode items = json.createArrayNode();
    items.add(item(command));
    body.set("payouts", items);
    JsonNode response = post("/v2/payouts", body, command.payoutId().toString());
    return submission(command, response);
  }

  @Override
  public Status poll(UUID payoutId) {
    String status = read(get("/v2/payouts/" + payoutId)).path("status").asString();
    if ("COMPLETED".equals(status)) {
      return Status.COMPLETED;
    }
    return FAILED_STATUSES.contains(status) ? Status.FAILED : Status.PENDING;
  }

  private ObjectNode item(Command c) {
    ObjectNode node = json.createObjectNode();
    node.put("id", c.payoutId().toString());
    node.put("amount", c.amountKrw());
    node.put("bankCode", c.bankCode());
    node.put("accountNumber", c.accountNo());
    node.put("scheduleType", "EXPRESS");
    return node;
  }

  private Submission submission(Command command, JsonNode response) {
    for (JsonNode row : response) {
      if (command.payoutId().toString().equals(row.path("id").asString())) {
        return toSubmission(command, row.path("status").asString());
      }
    }
    throw new IllegalStateException("provider response missing payout item");
  }

  private Submission toSubmission(Command command, String status) {
    if (SENT_STATUSES.contains(status)) {
      return new Submission(Outcome.SENT, command.payoutId().toString());
    }
    if (FAILED_STATUSES.contains(status)) {
      return new Submission(Outcome.FAILED, command.payoutId().toString());
    }
    throw new IllegalStateException("unknown payout status from provider");
  }

  private JsonNode post(String path, JsonNode body, String idempotencyKey) {
    String cipher = jwe().encrypt(body.toString());
    String raw =
        client
            .post()
            .uri(path)
            .header(HttpHeaders.AUTHORIZATION, basicAuth())
            .header(SECURITY_MODE_HEADER, "ENCRYPTION")
            .header(IDEMPOTENCY_HEADER, idempotencyKey)
            .contentType(MediaType.TEXT_PLAIN)
            .body(cipher)
            .retrieve()
            .body(String.class);
    return read(raw);
  }

  private String get(String path) {
    return client
        .get()
        .uri(path)
        .header(HttpHeaders.AUTHORIZATION, basicAuth())
        .retrieve()
        .body(String.class);
  }

  private JsonNode read(String raw) {
    String plain = raw != null && TossJwe.isCompact(raw) ? jwe().decrypt(raw) : raw;
    return json.readTree(plain);
  }

  private TossJwe jwe() {
    return new TossJwe(resolve(PAYOUT_SECURITY_KEY, properties.securityKey()), clock);
  }

  private String basicAuth() {
    String token = resolve(PAYOUT_SECRET_KEY, properties.secretKey()) + ":";
    return "Basic " + Base64.getEncoder().encodeToString(token.getBytes(StandardCharsets.UTF_8));
  }

  /** Control-center value first, env fallback second. Refuses when disabled or unset. */
  private String resolve(String storedKey, String envValue) {
    if (!credentials.enabled(VENDOR)) {
      throw new IllegalStateException("toss payout is disabled");
    }
    return credentials
        .secret(storedKey)
        .or(() -> Optional.ofNullable(envValue).filter(v -> !v.isBlank()))
        .orElseThrow(() -> new IllegalStateException("toss payout keys not configured"));
  }
}
