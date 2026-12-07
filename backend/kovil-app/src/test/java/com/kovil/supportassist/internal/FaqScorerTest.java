package com.kovil.supportassist.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.supportassist.internal.FaqRepository.FaqPage;
import java.util.List;
import org.junit.jupiter.api.Test;

class FaqScorerTest {

  private static final FaqPage REFUND =
      new FaqPage("faq-refund", "Refund policy", "Refunds take 3 business days after return.");
  private static final FaqPage SHIPPING =
      new FaqPage("faq-shipping", "Shipping time", "Orders ship within 2 days of payment.");

  @Test
  void picksPageWithMostSharedTokens() {
    var best = FaqScorer.best(List.of(SHIPPING, REFUND), "how long do refunds take");

    assertThat(best).map(FaqPage::slug).contains("faq-refund");
  }

  @Test
  void returnsEmptyWhenNothingShared() {
    assertThat(FaqScorer.best(List.of(REFUND, SHIPPING), "gift wrapping colour")).isEmpty();
  }

  @Test
  void dropsSingleCharacterTokens() {
    assertThat(FaqScorer.tokens("a b Refund")).containsExactly("refund");
  }
}
