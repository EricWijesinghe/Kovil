package com.kovil.ai.api;

import com.kovil.ai.api.AiProvider.ChatMessage;
import com.kovil.ai.api.AiProvider.Completion;
import com.kovil.ai.api.AiProvider.Embedding;
import java.util.List;
import java.util.Optional;

/**
 * Only entry point for model calls. Redacts text, enforces the registry (global and per-feature
 * switches, pinned model, KRW prices and monthly caps), records usage and logs prompt hashes. Empty
 * means "use your rule or template path": AI is off, the feature is off, the model is unpriced, or
 * the budget is spent. Callers never see an error for those cases.
 */
public interface AiGateway {

  boolean enabled();

  Optional<Embedding> embed(AiFeature feature, String text);

  Optional<Completion> converse(AiFeature feature, String system, List<ChatMessage> messages);
}
