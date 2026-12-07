package com.kovil.ai.internal;

import com.kovil.ai.api.AiBudgetExceededException;
import com.kovil.ai.api.AiFeature;
import com.kovil.ai.api.AiGateway;
import com.kovil.ai.api.AiProvider;
import com.kovil.ai.api.AiProvider.ChatMessage;
import com.kovil.ai.api.AiProvider.Completion;
import com.kovil.ai.api.AiProvider.Embedding;
import com.kovil.ai.api.AiProvider.TokenUsage;
import com.kovil.ai.api.PiiRedactor;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Redact, check budget (fail closed), call, record usage, log a prompt hash only. */
@Component
class DefaultAiGateway implements AiGateway {

  private static final Logger LOG = LoggerFactory.getLogger(DefaultAiGateway.class);
  private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
  // shortcut: fixed per-call reservation, settled to actual usage after the call; upgrade to a
  // per-feature max-output estimate once providers report prompt size up front.
  static final long RESERVATION_TOKENS = 4_000L;

  private final AiProvider provider;
  private final AiUsageRepository usage;
  private final AiProperties props;

  DefaultAiGateway(AiProvider provider, AiUsageRepository usage, AiProperties props) {
    this.provider = provider;
    this.usage = usage;
    this.props = props;
  }

  @Override
  public boolean enabled() {
    return provider.enabled();
  }

  @Override
  public Optional<Embedding> embed(AiFeature feature, String text) {
    if (!provider.enabled()) {
      return Optional.empty();
    }
    String clean = PiiRedactor.redact(text);
    return Optional.of(metered(feature, clean, () -> provider.embed(clean), Embedding::usage));
  }

  @Override
  public Optional<Completion> converse(
      AiFeature feature, String system, List<ChatMessage> messages) {
    if (!provider.enabled()) {
      return Optional.empty();
    }
    List<ChatMessage> clean =
        messages.stream()
            .map(m -> new ChatMessage(m.role(), PiiRedactor.redact(m.text())))
            .toList();
    return Optional.of(
        metered(
            feature, clean.toString(), () -> provider.converse(system, clean), Completion::usage));
  }

  /**
   * Reserves a fixed token estimate before the call (atomic, fail closed), then settles it with the
   * real count. A failed call settles to zero so a provider outage does not drain the budget.
   */
  private <T> T metered(
      AiFeature feature, String redactedPrompt, Supplier<T> call, Function<T, TokenUsage> usageOf) {
    LocalDate month = LocalDate.now(SEOUL).withDayOfMonth(1);
    reserve(feature, month);
    T result;
    try {
      result = call.get();
    } catch (RuntimeException e) {
      usage.settle(month, RESERVATION_TOKENS, 0L);
      throw e;
    }
    TokenUsage tokens = usageOf.apply(result);
    usage.settle(month, RESERVATION_TOKENS, tokens.inputTokens() + tokens.outputTokens());
    record(feature, redactedPrompt, tokens);
    return result;
  }

  private void reserve(AiFeature feature, LocalDate month) {
    long cap = props.monthlyTokenBudget();
    if (!usage.tryReserve(month, RESERVATION_TOKENS, cap)) {
      throw new AiBudgetExceededException(feature, usage.tokensSince(month), cap);
    }
  }

  private void record(AiFeature feature, String redactedPrompt, TokenUsage tokens) {
    usage.record(LocalDate.now(SEOUL), feature, tokens);
    LOG.info(
        "ai call feature={} promptSha256={} inTokens={} outTokens={}",
        feature,
        sha256Hex(redactedPrompt),
        tokens.inputTokens(),
        tokens.outputTokens());
  }

  static String sha256Hex(String text) {
    try {
      byte[] digest =
          MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(digest);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 unavailable", e);
    }
  }
}
