package com.kovil.ai.api;

import java.util.List;

/** Port to a model vendor. Application code reaches models through {@link AiGateway} only. */
public interface AiProvider {

  record TokenUsage(int inputTokens, int outputTokens) {
    public static final TokenUsage NONE = new TokenUsage(0, 0);
  }

  record Embedding(float[] vector, TokenUsage usage) {}

  record Completion(String text, TokenUsage usage) {}

  enum Role {
    USER,
    ASSISTANT
  }

  record ChatMessage(Role role, String text) {}

  /** False for the noop adapter: nothing is sent and the gateway returns empty. */
  boolean enabled();

  Embedding embed(String text);

  /** shortcut: no tool-use parameter yet, add when an assistant needs tools. */
  Completion converse(String system, List<ChatMessage> messages);
}
