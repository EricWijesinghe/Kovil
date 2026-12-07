package com.kovil.catalog.internal;

import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Suggests a category on submit. Rules first, embeddings only when rules are weak. Never changes
 * the product.
 */
@Service
class ProductCategorizer {

  private static final Logger LOG = LoggerFactory.getLogger(ProductCategorizer.class);

  private final CategoryRules rules = new CategoryRules();
  private final PiiRedactor redactor;
  private final CategoryEmbedder embedder;
  private final CatalogQueryRepository queries;
  private final ProductCategorySuggestionRepository suggestions;

  ProductCategorizer(
      PiiRedactor redactor,
      CategoryEmbedder embedder,
      CatalogQueryRepository queries,
      ProductCategorySuggestionRepository suggestions) {
    this.redactor = redactor;
    this.embedder = embedder;
    this.queries = queries;
    this.suggestions = suggestions;
  }

  void suggest(long productId, String title, String description) {
    String text = redactor.redact(title + "\n" + description);
    resolve(text)
        .flatMap(s -> queries.categoryIdBySlug(s.slug()).map(id -> new Resolved(id, s)))
        .ifPresent(
            r -> suggestions.upsert(productId, r.categoryId(), r.s().confidence(), r.s().source()));
  }

  private Optional<Suggestion> resolve(String redactedText) {
    Optional<CategoryRules.Match> rule = rules.classify(redactedText);
    if (rule.isPresent() && rule.get().confidence() >= CategoryRules.AUTO_ACCEPT) {
      return rule.map(m -> new Suggestion(m.slug(), m.confidence(), "RULES"));
    }
    Optional<Suggestion> embedded = embed(redactedText);
    if (embedded.isPresent()) {
      return embedded;
    }
    return rule.map(m -> new Suggestion(m.slug(), m.confidence(), "RULES"));
  }

  /** Embedding outage must not block submit: log and keep the rules result. */
  private Optional<Suggestion> embed(String redactedText) {
    try {
      return embedder
          .nearest(redactedText)
          .map(m -> new Suggestion(m.slug(), m.score(), "EMBEDDING"));
    } catch (RuntimeException e) {
      LOG.warn(
          "category embedding fallback failed, using rules only: {}", e.getClass().getSimpleName());
      return Optional.empty();
    }
  }

  private record Suggestion(String slug, double confidence, String source) {}

  private record Resolved(long categoryId, Suggestion s) {}
}
