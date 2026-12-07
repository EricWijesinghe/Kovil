package com.kovil.catalog.internal;

import java.util.Optional;

/** Port for text embeddings. The in-region ai adapter implements it; absent means FTS only. */
@FunctionalInterface
interface QueryEmbedder {

  /** Empty when no embedding model is configured. Input must already be PII-redacted. */
  Optional<float[]> embed(String text);
}
