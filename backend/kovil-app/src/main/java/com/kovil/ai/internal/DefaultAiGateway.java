package com.kovil.ai.internal;

import com.kovil.ai.api.AiFeature;
import com.kovil.ai.api.AiGateway;
import com.kovil.ai.api.AiProvider;
import com.kovil.ai.api.AiProvider.ChatMessage;
import com.kovil.ai.api.AiProvider.Completion;
import com.kovil.ai.api.AiProvider.Embedding;
import com.kovil.ai.api.AiProvider.TokenUsage;
import com.kovil.ai.api.PiiRedactor;
import com.kovil.system.SettingsService;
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

/**
 * Enforces the registry before any model call: global and per-feature switches, the feature's
 * pinned model, KRW prices per model, and the environment and feature monthly caps. Anything that
 * is off, unpriced or over budget returns empty so callers take their rule or template path.
 */
@Component
class DefaultAiGateway implements AiGateway {

  private static final Logger LOG = LoggerFactory.getLogger(DefaultAiGateway.class);
  private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
  private static final long PER_MTOK = 1_000_000L;
  private static final String DEFAULT_MODEL = "default";
  // shortcut: fixed per-call reservation, settled to actual usage after the call; upgrade to a
  // per-feature max-output estimate once providers report prompt size up front.
  static final long RESERVATION_TOKENS = 4_000L;

  private final AiProvider provider;
  private final AiUsageRepository usage;
  private final AiProperties props;
  private final SettingsService settings;

  DefaultAiGateway(
      AiProvider provider, AiUsageRepository usage, AiProperties props, SettingsService settings) {
    this.provider = provider;
    this.usage = usage;
    this.props = props;
    this.settings = settings;
  }

  /** A call that passed every registry check, with its model and KRW prices resolved. */
  record Admitted(AiFeature feature, String modelId, long inputKrwPerMtok, long outputKrwPerMtok) {}

  @Override
  public boolean enabled() {
    return provider.enabled() && settings.resolveBool("ai.enabled");
  }

  @Override
  public Optional<Embedding> embed(AiFeature feature, String text) {
    return admit(feature, props.embeddingModel())
        .flatMap(
            call -> {
              String clean = PiiRedactor.redact(text);
              return metered(
                  call, clean, () -> provider.embed(call.modelId(), clean), Embedding::usage);
            });
  }

  @Override
  public Optional<Completion> converse(
      AiFeature feature, String system, List<ChatMessage> messages) {
    return admit(feature, chatModelFor(feature))
        .flatMap(
            call -> {
              List<ChatMessage> clean =
                  messages.stream()
                      .map(m -> new ChatMessage(m.role(), PiiRedactor.redact(m.text())))
                      .toList();
              return metered(
                  call,
                  clean.toString(),
                  () -> provider.converse(call.modelId(), system, clean),
                  Completion::usage);
            });
  }

  /** Checks the global and feature switches, then resolves the model and its prices. */
  Optional<Admitted> admit(AiFeature feature, String modelId) {
    if (!enabled()) {
      return Optional.empty();
    }
    String key = AiUsageRepository.scopeOf(feature);
    if (!settings.resolveBool("ai.features." + key + ".enabled")) {
      return Optional.empty();
    }
    Optional<AiModel> model = AiModel.byModelId(modelId);
    if (model.isEmpty()) {
      LOG.warn("ai model not in price table, falling back feature={}", feature);
      return Optional.empty();
    }
    long in = settings.resolveLong("ai.price." + model.get().slug() + ".input_krw_per_mtok");
    long out =
        model.get().hasOutputPrice()
            ? settings.resolveLong("ai.price." + model.get().slug() + ".output_krw_per_mtok")
            : 0L;
    return Optional.of(new Admitted(feature, modelId, in, out));
  }

  /** Feature pin from the registry; "default" means the configured chat model. */
  private String chatModelFor(AiFeature feature) {
    String pin =
        settings.resolveText("ai.features." + AiUsageRepository.scopeOf(feature) + ".model");
    if (DEFAULT_MODEL.equals(pin)) {
      return props.effectiveChatModel();
    }
    return AiModel.bySlug(pin)
        .map(m -> props.routedChatModel(m.modelId()))
        .orElseGet(props::effectiveChatModel);
  }

  /**
   * Holds a worst-case KRW reservation before the call (fail closed), then settles it with the real
   * cost. A failed call settles to zero so a provider outage does not drain the budget.
   */
  private <T> Optional<T> metered(
      Admitted call, String redactedPrompt, Supplier<T> invoke, Function<T, TokenUsage> usageOf) {
    LocalDate month = LocalDate.now(SEOUL).withDayOfMonth(1);
    AiFeature feature = call.feature();
    long reserve =
        costKrw(call, new TokenUsage((int) RESERVATION_TOKENS, (int) RESERVATION_TOKENS));
    long envCap = settings.resolveLong("ai.monthly_budget_krw");
    long featureCap =
        settings.resolveLong("ai.features." + AiUsageRepository.scopeOf(feature) + ".budget_krw");
    boolean hardStop = settings.resolveBool("ai.hard_stop_on_budget");
    if (!usage.tryReserve(
        month,
        feature,
        reserve,
        hardStop ? envCap : AiUsageRepository.UNCAPPED,
        hardStop ? featureCap : AiUsageRepository.UNCAPPED)) {
      LOG.warn("ai budget reached, falling back feature={}", feature);
      return Optional.empty();
    }
    T result;
    try {
      result = invoke.get();
    } catch (RuntimeException e) {
      usage.settle(month, feature, reserve, 0L);
      throw e;
    }
    TokenUsage tokens = usageOf.apply(result);
    long actual = costKrw(call, tokens);
    usage.settle(month, feature, reserve, actual);
    usage.record(LocalDate.now(SEOUL), feature, tokens, actual);
    LOG.info(
        "ai call feature={} promptSha256={} inTokens={} outTokens={} krw={}",
        feature,
        sha256Hex(redactedPrompt),
        tokens.inputTokens(),
        tokens.outputTokens(),
        actual);
    alertIfNeeded(month, feature, envCap, featureCap);
    return Optional.of(result);
  }

  /** Rounds up so a call never costs less than it will be billed. */
  static long costKrw(Admitted call, TokenUsage tokens) {
    long micro =
        tokens.inputTokens() * call.inputKrwPerMtok()
            + tokens.outputTokens() * call.outputKrwPerMtok();
    return Math.ceilDiv(micro, PER_MTOK);
  }

  private void alertIfNeeded(LocalDate month, AiFeature feature, long envCap, long featureCap) {
    long warnPct = settings.resolveLong("ai.budget_warn_pct");
    checkScope("env", usage.spent(month, AiUsageRepository.ENV_SCOPE), envCap, warnPct);
    checkScope(
        AiUsageRepository.scopeOf(feature),
        usage.spent(month, AiUsageRepository.scopeOf(feature)),
        featureCap,
        warnPct);
  }

  private static void checkScope(String scope, long spent, long cap, long warnPct) {
    if (cap <= 0) {
      return;
    }
    long pct = spent * 100 / cap;
    if (pct >= 100) {
      LOG.error("ai budget exhausted scope={} spentKrw={} capKrw={}", scope, spent, cap);
    } else if (pct >= warnPct) {
      LOG.warn("ai budget at {}% scope={} spentKrw={} capKrw={}", pct, scope, spent, cap);
    }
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
