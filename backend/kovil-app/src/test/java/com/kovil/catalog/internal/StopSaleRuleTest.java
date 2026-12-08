package com.kovil.catalog.internal;

import static com.kovil.catalog.internal.ProductStatus.DELISTED;
import static com.kovil.catalog.internal.ProductStatus.DRAFT;
import static com.kovil.catalog.internal.ProductStatus.LIVE;
import static com.kovil.catalog.internal.ProductStatus.PAUSED;
import static com.kovil.catalog.internal.ProductStatus.PENDING_REVIEW;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.web.ApiException;
import org.junit.jupiter.api.Test;

class StopSaleRuleTest {

  @Test
  void stopAndResumeMoveBetweenLiveAndPaused() {
    assertThat(LIVE.moveTo(PAUSED)).isEqualTo(PAUSED);
    assertThat(PAUSED.moveTo(LIVE)).isEqualTo(LIVE);
  }

  @Test
  void cannotStopSaleOnUnpublishedOrDelistedProduct() {
    assertThatThrownBy(() -> DRAFT.moveTo(PAUSED)).isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> DELISTED.moveTo(PAUSED)).isInstanceOf(ApiException.class);
  }

  @Test
  void stockAndPriceStayEditableWhileLiveOrPaused() {
    assertThat(LIVE.isStockPriceEditable()).isTrue();
    assertThat(PAUSED.isStockPriceEditable()).isTrue();
    assertThat(DRAFT.isStockPriceEditable()).isTrue();
    assertThat(PENDING_REVIEW.isStockPriceEditable()).isFalse();
    assertThat(DELISTED.isStockPriceEditable()).isFalse();
  }
}
