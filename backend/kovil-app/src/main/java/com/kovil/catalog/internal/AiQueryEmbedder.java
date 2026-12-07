package com.kovil.catalog.internal;

import com.kovil.ai.api.AiFeature;
import com.kovil.ai.api.AiGateway;
import com.kovil.ai.api.AiProvider.Embedding;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Query and title vectors via the ai gateway. Empty means FTS only. */
@Component
class AiQueryEmbedder implements QueryEmbedder {

  private final AiGateway ai;

  AiQueryEmbedder(AiGateway ai) {
    this.ai = ai;
  }

  @Override
  public Optional<float[]> embed(String text) {
    return ai.embed(AiFeature.SEARCH, text).map(Embedding::vector);
  }
}
