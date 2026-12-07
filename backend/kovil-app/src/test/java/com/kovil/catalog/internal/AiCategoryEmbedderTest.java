package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.ai.api.AiFeature;
import com.kovil.ai.api.AiGateway;
import com.kovil.ai.api.AiProvider.Embedding;
import com.kovil.ai.api.AiProvider.TokenUsage;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class AiCategoryEmbedderTest {

  private final AiGateway ai = mock(AiGateway.class);
  private final AiCategoryEmbedder embedder = new AiCategoryEmbedder(ai);

  @Test
  void disabledAiReturnsEmpty() {
    when(ai.enabled()).thenReturn(false);

    assertThat(embedder.nearest("tee")).isEmpty();
  }

  @Test
  void picksNearestProfileAboveFloor() {
    when(ai.enabled()).thenReturn(true);
    when(ai.embed(any(), anyString()))
        .thenAnswer(
            inv -> {
              String text = inv.getArgument(1);
              // query vector points at the "tops" profile below
              float[] v = text.contains("shirt") ? new float[] {1f, 0f} : new float[] {0f, 1f};
              return Optional.of(new Embedding(v, TokenUsage.NONE));
            });
    when(ai.embed(AiFeature.CATEGORIZATION, "blue shirt"))
        .thenReturn(Optional.of(new Embedding(new float[] {1f, 0f}, TokenUsage.NONE)));

    assertThat(embedder.nearest("blue shirt")).map(CategoryEmbedder.Match::slug).contains("tops");
  }
}
