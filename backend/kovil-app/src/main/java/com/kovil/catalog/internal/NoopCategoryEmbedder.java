package com.kovil.catalog.internal;

import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * shortcut: no embedding adapter until ai-core AiProvider exists, rules-only, upgrade with ai-core.
 */
@Component
class NoopCategoryEmbedder implements CategoryEmbedder {

  @Override
  public Optional<Match> nearest(String redactedText) {
    return Optional.empty();
  }
}
