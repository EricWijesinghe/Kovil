package com.kovil.ai.internal;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * AI settings. Off by default (noop adapter). Residency: Titan embeddings run in ap-northeast-2;
 * Claude calls use the bare model id unless allow-cross-region is set (ADR-038, PIPA art. 28-8).
 */
@ConfigurationProperties("kovil.ai")
public record AiProperties(
    boolean enabled,
    String region,
    String embeddingModel,
    String chatModel,
    boolean allowCrossRegion,
    String crossRegionPrefix) {

  static final String DEFAULT_REGION = "ap-northeast-2";
  static final String DEFAULT_EMBEDDING_MODEL = "amazon.titan-embed-text-v2:0";
  static final String DEFAULT_CHAT_MODEL = "anthropic.claude-opus-5-5";
  static final String DEFAULT_PREFIX = "global";

  public AiProperties {
    region = blankToDefault(region, DEFAULT_REGION);
    embeddingModel = blankToDefault(embeddingModel, DEFAULT_EMBEDDING_MODEL);
    chatModel = blankToDefault(chatModel, DEFAULT_CHAT_MODEL);
    crossRegionPrefix = blankToDefault(crossRegionPrefix, DEFAULT_PREFIX);
    if (enabled) {
      validateResidency(allowCrossRegion, chatModel, crossRegionPrefix);
    }
  }

  /** Configured default chat model id as sent to Bedrock. */
  String effectiveChatModel() {
    return routedChatModel(chatModel);
  }

  /**
   * Chat model id sent to Bedrock: prefixed only when cross-region routing is explicitly allowed.
   */
  String routedChatModel(String modelId) {
    if (!allowCrossRegion || isPrefixed(modelId)) {
      return modelId;
    }
    return crossRegionPrefix + "." + modelId;
  }

  private static void validateResidency(
      boolean allowCrossRegion, String chatModel, String crossRegionPrefix) {
    if (!"global".equals(crossRegionPrefix) && !"us".equals(crossRegionPrefix)) {
      throw new IllegalStateException("kovil.ai.cross-region-prefix must be global or us");
    }
    if (!allowCrossRegion && isPrefixed(chatModel)) {
      throw new IllegalStateException(
          "kovil.ai.chat-model has a cross-region prefix; set kovil.ai.allow-cross-region=true");
    }
  }

  private static boolean isPrefixed(String model) {
    return model.startsWith("global.") || model.startsWith("us.");
  }

  private static String blankToDefault(String value, String fallback) {
    return value == null || value.isBlank() ? fallback : value.strip();
  }
}
