package com.kovil.catalog.internal;

import java.util.Optional;

/**
 * Embedding fallback port. Receives redacted text only. Bridge to com.kovil.ai.api.AiProvider when
 * ai-core lands (Bedrock, in-region embeddings, ADR-037).
 */
interface CategoryEmbedder {

  /** Nearest category slug and similarity score in [0,1]. */
  record Match(String slug, double score) {}

  Optional<Match> nearest(String redactedText);
}
