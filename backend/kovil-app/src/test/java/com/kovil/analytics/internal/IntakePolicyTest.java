package com.kovil.analytics.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.analytics.api.AnalyticsDtos.ClientEvent;
import com.kovil.analytics.api.AnalyticsDtos.IntakeBatch;
import com.kovil.shared.web.ApiException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class IntakePolicyTest {

  private static final UUID ANON = UUID.fromString("0190f2a4-7c1e-7d2b-9a3f-000000000001");

  @Test
  void withoutConsentNothingIsKept() {
    IntakeBatch batch = new IntakeBatch(false, null, null, List.of(view(7L)));

    assertThat(IntakePolicy.validate(batch)).isEmpty();
  }

  @Test
  void consentedViewCarriesAnonAndClickIds() {
    UUID click = UUID.randomUUID();
    IntakeBatch batch = new IntakeBatch(true, ANON, click, List.of(view(7L)));

    List<IntakePolicy.ValidEvent> valid = IntakePolicy.validate(batch);

    assertThat(valid)
        .containsExactly(new IntakePolicy.ValidEvent(EventType.PRODUCT_VIEW, 7L, ANON, click));
  }

  @Test
  void serverOnlyStepsAreRejectedFromClients() {
    IntakeBatch batch = new IntakeBatch(true, ANON, null, List.of(new ClientEvent("PURCHASE", 7L)));

    assertThatInvalid(batch);
  }

  @Test
  void unknownTypeIsRejected() {
    assertThatInvalid(new IntakeBatch(true, ANON, null, List.of(new ClientEvent("nope", 7L))));
  }

  @Test
  void nonPositiveProductIsRejected() {
    assertThatInvalid(new IntakeBatch(true, ANON, null, List.of(view(0L))));
    assertThatInvalid(new IntakeBatch(true, ANON, null, List.of(view(null))));
  }

  @Test
  void consentWithoutAnonIdIsRejected() {
    assertThatInvalid(new IntakeBatch(true, null, null, List.of(view(7L))));
  }

  @Test
  void oversizedBatchIsRejected() {
    List<ClientEvent> events = java.util.Collections.nCopies(IntakePolicy.MAX_BATCH + 1, view(7L));

    assertThatInvalid(new IntakeBatch(true, ANON, null, events));
  }

  private static ClientEvent view(Long productId) {
    return new ClientEvent("PRODUCT_VIEW", productId);
  }

  private static void assertThatInvalid(IntakeBatch batch) {
    assertThatThrownBy(() -> IntakePolicy.validate(batch))
        .isInstanceOf(ApiException.class)
        .extracting(e -> ((ApiException) e).code())
        .isEqualTo(IntakePolicy.INVALID);
  }
}
