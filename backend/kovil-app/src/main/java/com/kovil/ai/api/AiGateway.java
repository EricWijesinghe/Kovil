package com.kovil.ai.api;

import com.kovil.ai.api.AiProvider.ChatMessage;
import com.kovil.ai.api.AiProvider.Completion;
import com.kovil.ai.api.AiProvider.Embedding;
import java.util.List;
import java.util.Optional;

/**
 * Only entry point for model calls. Redacts text, enforces the per-env token budget, records usage
 * and logs prompt hashes. Empty when AI is disabled; throws {@link AiBudgetExceededException} when
 * the monthly cap is reached, so callers fall back to their rule path.
 */
public interface AiGateway {

  boolean enabled();

  Optional<Embedding> embed(AiFeature feature, String text);

  Optional<Completion> converse(AiFeature feature, String system, List<ChatMessage> messages);
}
