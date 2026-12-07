package com.kovil.catalog.internal;

import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProductCategorizerTest {

  private static final long PRODUCT = 9L;
  private static final long TOPS_ID = 3L;

  private final CategoryEmbedder embedder = mock(CategoryEmbedder.class);
  private final CatalogQueryRepository queries = mock(CatalogQueryRepository.class);
  private final ProductCategorySuggestionRepository suggestions =
      mock(ProductCategorySuggestionRepository.class);
  private ProductCategorizer categorizer;

  @BeforeEach
  void setUp() {
    categorizer = new ProductCategorizer(new PiiRedactor(), embedder, queries, suggestions);
    when(queries.categoryIdBySlug(anyString())).thenReturn(Optional.of(TOPS_ID));
  }

  @Test
  void strongRulesSkipTheEmbeddingFallback() {
    categorizer.suggest(PRODUCT, "linen shirt", "tshirt cotton");

    verify(embedder, never()).nearest(anyString());
    verify(suggestions).upsert(eq(PRODUCT), eq(TOPS_ID), anyDouble(), eq("RULES"));
  }

  @Test
  void weakRulesUseEmbeddingMatch() {
    when(embedder.nearest(anyString()))
        .thenReturn(Optional.of(new CategoryEmbedder.Match("tops", 0.82)));

    categorizer.suggest(PRODUCT, "dress shirt", "");

    verify(suggestions).upsert(PRODUCT, TOPS_ID, 0.82, "EMBEDDING");
  }

  @Test
  void embeddingOutageKeepsRulesResult() {
    when(embedder.nearest(anyString())).thenThrow(new IllegalStateException("bedrock down"));

    categorizer.suggest(PRODUCT, "dress shirt", "");

    verify(suggestions).upsert(eq(PRODUCT), eq(TOPS_ID), anyDouble(), eq("RULES"));
  }

  @Test
  void noSignalWritesNothing() {
    categorizer.suggest(PRODUCT, "kitchen knife", "");

    verify(suggestions, never()).upsert(anyLong(), anyLong(), anyDouble(), anyString());
  }
}
