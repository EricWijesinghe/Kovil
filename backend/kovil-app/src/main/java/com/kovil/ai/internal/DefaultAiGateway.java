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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Redact, check budget (fail closed), call, record usage, log a prompt hash only. */
@Component
class DefaultAiGateway implements AiGateway {

  private static final Logger LOG = LoggerFactory.getLogger(DefaultAiGateway.class);
  private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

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
    requireBudget(feature);
    Embedding result = provider.embed(clean);
    record(feature, clean, result.usage());
    return Optional.of(result);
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
    requireBudget(feature);
    Completion result = provider.converse(system, clean);
    record(feature, clean.toString(), result.usage());
    return Optional.of(result);
  }

  private void requireBudget(AiFeature feature) {
    LocalDate monthStart = LocalDate.now(SEOUL).withDayOfMonth(1);
    long used = usage.tokensSince(monthStart);
    if (used >= props.monthlyTokenBudget()) {
      throw new AiBudgetExceededException(feature, used, props.monthlyTokenBudget());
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
