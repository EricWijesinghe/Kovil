package com.kovil.ai.internal;

import java.util.Arrays;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Models the registry can price and feature settings can pin. The slug is the suffix of the {@code
 * ai.price.<slug>.*} and {@code ai.features.<feature>.model} setting keys.
 */
enum AiModel {
  CLAUDE_OPUS("claude_opus", "anthropic.claude-opus-5-5"),
  CLAUDE_HAIKU("claude_haiku", "anthropic.claude-haiku-5-5"),
  TITAN_EMBED("titan_embed", "amazon.titan-embed-text-v2:0");

  /** Cross-region routing prefixes that do not change which model is priced. */
  private static final Pattern REGION_PREFIX = Pattern.compile("^(global|us)\\.");

  private final String slug;
  private final String modelId;

  AiModel(String slug, String modelId) {
    this.slug = slug;
    this.modelId = modelId;
  }

  String slug() {
    return slug;
  }

  String modelId() {
    return modelId;
  }

  /** Embedding models bill input tokens only. */
  boolean hasOutputPrice() {
    return this != TITAN_EMBED;
  }

  static Optional<AiModel> bySlug(String slug) {
    return Arrays.stream(values()).filter(m -> m.slug.equals(slug)).findFirst();
  }

  static Optional<AiModel> byModelId(String id) {
    String bare = REGION_PREFIX.matcher(id).replaceFirst("");
    return Arrays.stream(values()).filter(m -> m.modelId.equals(bare)).findFirst();
  }
}
