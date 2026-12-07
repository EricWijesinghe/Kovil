package com.kovil.catalog.internal;

import com.kovil.system.api.FeatureFlags;
import com.kovil.system.api.FlagSubject;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Decides whether a query uses hybrid (FTS + vector) ranking and yields its pgvector literal. */
@Component
class SemanticRerank {

  static final String FLAG = "search.semantic";
  static final int EMBEDDING_DIM = 1024;

  private final FeatureFlags flags;
  private final QueryEmbeddingCache embeddings;

  SemanticRerank(FeatureFlags flags, QueryEmbeddingCache embeddings) {
    this.flags = flags;
    this.embeddings = embeddings;
  }

  /** Present only for a text query under RELEVANCE with the flag on and a usable vector. */
  Optional<String> vectorFor(ProductQuery q) {
    if (q.text() == null || q.sort() != ProductSort.RELEVANCE) {
      return Optional.empty();
    }
    if (!flags.isEnabled(FLAG, FlagSubject.anonymous(q.lang()))) {
      return Optional.empty();
    }
    return embeddings
        .vectorFor(q.text())
        .filter(SemanticRerank::isUsable)
        .map(SemanticRerank::literal);
  }

  static boolean isUsable(float[] v) {
    if (v.length != EMBEDDING_DIM) {
      return false;
    }
    for (float f : v) {
      if (!Float.isFinite(f)) {
        return false;
      }
    }
    return true;
  }

  /** pgvector text form, e.g. [0.1,-0.2]. */
  static String literal(float[] v) {
    StringBuilder sb = new StringBuilder("[");
    for (int i = 0; i < v.length; i++) {
      if (i > 0) {
        sb.append(',');
      }
      sb.append(v[i]);
    }
    return sb.append(']').toString();
  }
}
