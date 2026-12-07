package com.kovil.catalog.internal;

import java.util.Optional;

/**
 * Category fallback port. Receives redacted text only; AiCategoryEmbedder implements it (ADR-037).
 */
interface CategoryEmbedder {

  /** Nearest category slug and similarity score in [0,1]. */
  record Match(String slug, double score) {}

  Optional<Match> nearest(String redactedText);
}
