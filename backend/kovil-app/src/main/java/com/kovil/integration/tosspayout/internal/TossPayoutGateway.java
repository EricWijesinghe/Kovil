package com.kovil.integration.tosspayout.internal;

import com.kovil.settlement.api.PayoutGateway;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Base64;
import java.util.List;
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
 * /v2/payouts/{id} is the status poll. Refuses every call unless both keys are configured. Field
 * names of the item and response are UNVERIFIED (docs give field names only in prose).
 */
@Component
@ConditionalOnProperty(name = "kovil.payout.provider", havingValue = "toss")
class TossPayoutGateway implements PayoutGateway {

  private static final String SECURITY_MODE_HEADER = "TossPayments-api-security-mode";
  private static final String IDEMPOTENCY_HEADER = "Idempotency-Key";
  private static final Set<String> SENT_STATUSES =
      Set.of("REQUESTED", "APPROVAL_PENDING", "IN_PROGRESS", "COMPLETED");
  private static final Set<String> FAILED_STATUSES =
      Set.of("FAILED", "REJECTED", "APPROVAL_REJECTED", "APPROVAL_EXPIRED", "CANCELED", "DELETED");

  private final TossPayoutProperties properties;
  private final ObjectMapper json;
  private final Clock clock;
  private final RestClient client;

  TossPayoutGateway(TossPayoutProperties properties, ObjectMapper json, Clock clock) {
    this.properties = properties;
    this.json = json;
    this.clock = clock;
    var factory = new SimpleClientHttpRequestFactory();
    factory.setConnectTimeout(3_000);
    factory.setReadTimeout(10_000);
    this.client =
        RestClient.builder().baseUrl(properties.baseUrl()).requestFactory(factory).build();
  }

  @Override
  public List<Submission> submitAll(List<Command> commands) {
    if (commands.isEmpty()) {
      return List.of();
    }
    if (commands.size() > MAX_BATCH) {
      throw new IllegalArgumentException("payout batch exceeds " + MAX_BATCH);
    }
    String idempotencyKey = batchKey(commands);
    ArrayNode items = json.createArrayNode();
    commands.forEach(c -> items.add(item(c)));
    ObjectNode body = json.createObjectNode();
    body.set("payouts", items);
    JsonNode response = post("/v2/payouts", body, idempotencyKey);
    return commands.stream().map(c -> submission(c, response)).toList();
  }

  @Override
  public Submission submit(Command command) {
    return submitAll(List.of(command)).get(0);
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
    requireConfigured();
    return new TossJwe(properties.securityKey(), clock);
  }

  private String basicAuth() {
    requireConfigured();
    String token = properties.secretKey() + ":";
    return "Basic " + Base64.getEncoder().encodeToString(token.getBytes(StandardCharsets.UTF_8));
  }

  private void requireConfigured() {
    if (!properties.configured()) {
      throw new IllegalStateException("toss payout keys not configured");
    }
  }

  /** Deterministic per batch, so a resubmit of the same items reuses the provider key. */
  private static String batchKey(List<Command> commands) {
    String ids =
        commands.stream().map(c -> c.payoutId().toString()).reduce("", (a, b) -> a + "," + b);
    return UUID.nameUUIDFromBytes(ids.getBytes(StandardCharsets.UTF_8)).toString();
  }
}
