package com.kovil.catalog.internal;

import com.kovil.ai.api.AiFeature;
import com.kovil.ai.api.AiGateway;
import com.kovil.ai.api.AiProvider.Embedding;
import com.kovil.ai.api.Vectors;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * Category fallback: nearest keyword profile by cosine similarity of in-region embeddings. Profiles
 * are embedded once and cached. Empty when AI is disabled, over budget, or below the score floor.
 */
@Component
class AiCategoryEmbedder implements CategoryEmbedder {

  // Assumption: 0.5 floor, validate on the 500-item labelled set (docs/07-growth.md, >=90% target).
  static final double MIN_SCORE = 0.5;

  private final AiGateway ai;
  private final Map<String, float[]> profiles = new ConcurrentHashMap<>();

  AiCategoryEmbedder(AiGateway ai) {
    this.ai = ai;
  }

  @Override
  public Optional<Match> nearest(String redactedText) {
    if (!ai.enabled()) {
      return Optional.empty();
    }
    Optional<Embedding> query = ai.embed(AiFeature.CATEGORIZATION, redactedText);
    if (query.isEmpty()) {
      return Optional.empty();
    }
    Match best = null;
    for (Entry<String, List<String>> slug : CategoryKeywords.BY_SLUG.entrySet()) {
      Optional<float[]> profile = profile(slug.getKey(), slug.getValue());
      if (profile.isEmpty()) {
        continue;
      }
      double score = Vectors.cosine(query.get().vector(), profile.get());
      if (best == null || score > best.score()) {
        best = new Match(slug.getKey(), score);
      }
    }
    return best == null || best.score() < MIN_SCORE ? Optional.empty() : Optional.of(best);
  }

  private Optional<float[]> profile(String slug, List<String> words) {
    float[] cached = profiles.get(slug);
    if (cached != null) {
      return Optional.of(cached);
    }
    Optional<float[]> vector =
        ai.embed(AiFeature.CATEGORIZATION, String.join(", ", words)).map(Embedding::vector);
    vector.ifPresent(v -> profiles.put(slug, v));
    return vector;
  }
}
