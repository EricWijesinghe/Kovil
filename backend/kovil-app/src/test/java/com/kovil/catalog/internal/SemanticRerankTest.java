package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.system.api.FeatureFlags;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class SemanticRerankTest {

  private static final ProductQuery TEXT_RELEVANCE =
      new ProductQuery(null, "후드티", null, null, null, null, ProductSort.RELEVANCE, "ko");

  @Test
  void flagOffSkipsEmbeddingEntirely() {
    FeatureFlags flags = mock(FeatureFlags.class);
    when(flags.isEnabled(anyString(), any())).thenReturn(false);
    QueryEmbeddingCache cache = new QueryEmbeddingCache(t -> Optional.of(vector()));

    assertThat(new SemanticRerank(flags, cache).vectorFor(TEXT_RELEVANCE)).isEmpty();
  }

  @Test
  void flagOnWithTextRelevanceYieldsPgvectorLiteral() {
    FeatureFlags flags = mock(FeatureFlags.class);
    when(flags.isEnabled(anyString(), any())).thenReturn(true);
    QueryEmbeddingCache cache = new QueryEmbeddingCache(t -> Optional.of(vector()));

    Optional<String> lit = new SemanticRerank(flags, cache).vectorFor(TEXT_RELEVANCE);

    assertThat(lit).isPresent();
    assertThat(lit.get()).startsWith("[0.5,").endsWith(",0.5]");
  }

  @Test
  void nonTextOrNonRelevanceSortsNeverEmbed() {
    FeatureFlags flags = mock(FeatureFlags.class);
    when(flags.isEnabled(anyString(), any())).thenReturn(true);
    SemanticRerank rerank =
        new SemanticRerank(flags, new QueryEmbeddingCache(t -> Optional.of(vector())));
    ProductQuery noText =
        new ProductQuery(null, null, null, null, null, null, ProductSort.RELEVANCE, "ko");
    ProductQuery newest =
        new ProductQuery(null, "후드티", null, null, null, null, ProductSort.NEWEST, "ko");

    assertThat(rerank.vectorFor(noText)).isEmpty();
    assertThat(rerank.vectorFor(newest)).isEmpty();
  }

  @Test
  void wrongDimensionOrNonFiniteVectorIsRejected() {
    assertThat(SemanticRerank.isUsable(new float[] {1f, 2f})).isFalse();
    float[] nan = vector();
    nan[3] = Float.NaN;
    assertThat(SemanticRerank.isUsable(nan)).isFalse();
    assertThat(SemanticRerank.isUsable(vector())).isTrue();
  }

  private static float[] vector() {
    float[] v = new float[SemanticRerank.EMBEDDING_DIM];
    java.util.Arrays.fill(v, 0.5f);
    return v;
  }
}
