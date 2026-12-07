package com.kovil.sellerassist.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.ai.api.AiGateway;
import com.kovil.ai.api.AiProvider.Completion;
import com.kovil.ai.api.AiProvider.TokenUsage;
import com.kovil.sellerassist.api.SellerAssistDtos.ListingDraftRequest;
import com.kovil.sellerassist.api.SellerAssistDtos.LocalizedText;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class AiDraftWriterTest {

  private static final ListingDraftRequest REQUEST =
      new ListingDraftRequest("Oxford shirt", "Acme", "cotton", "blue", "M", "new", List.of());

  private final AiGateway ai = mock(AiGateway.class);
  private final AiDraftWriter writer = new AiDraftWriter(ai);

  @Test
  void aiDescriptionsReplaceTemplateButKeepSellerTitle() {
    String json = "{\"ko\":\"ko text\",\"en\":\"en text\",\"zh\":\"zh text\",\"vi\":\"vi text\"}";
    when(ai.converse(any(), anyString(), any()))
        .thenReturn(Optional.of(new Completion(json, new TokenUsage(10, 20))));

    List<LocalizedText> drafts = writer.compose(REQUEST);

    assertThat(drafts).hasSize(4);
    assertThat(drafts.get(1)).isEqualTo(new LocalizedText("en", "Acme Oxford shirt", "en text"));
  }

  @Test
  void brokenOrMissingModelOutputFallsBackToTemplate() {
    when(ai.converse(any(), anyString(), any()))
        .thenReturn(Optional.of(new Completion("sorry, no json here", new TokenUsage(1, 1))));
    List<LocalizedText> fallback = writer.compose(REQUEST);
    assertThat(fallback).isEqualTo(DraftComposer.compose(REQUEST));

    when(ai.converse(any(), anyString(), any())).thenThrow(new IllegalStateException("throttled"));
    assertThat(writer.compose(REQUEST)).isEqualTo(DraftComposer.compose(REQUEST));
  }

  @Test
  void disabledAiUsesTemplate() {
    when(ai.converse(any(), anyString(), any())).thenReturn(Optional.empty());

    assertThat(writer.compose(REQUEST)).isEqualTo(DraftComposer.compose(REQUEST));
  }
}
