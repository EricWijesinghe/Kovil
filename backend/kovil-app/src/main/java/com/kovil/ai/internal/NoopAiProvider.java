package com.kovil.ai.internal;

import com.kovil.ai.api.AiProvider;
import java.util.List;

/** Used when kovil.ai.enabled is false. The gateway never calls it; direct calls fail loudly. */
final class NoopAiProvider implements AiProvider {

  @Override
  public boolean enabled() {
    return false;
  }

  @Override
  public Embedding embed(String modelId, String text) {
    throw new IllegalStateException("AI provider not configured");
  }

  @Override
  public Completion converse(String modelId, String system, List<ChatMessage> messages) {
    throw new IllegalStateException("AI provider not configured");
  }
}
