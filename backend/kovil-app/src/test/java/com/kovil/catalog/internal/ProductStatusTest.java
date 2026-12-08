package com.kovil.catalog.internal;

import static com.kovil.catalog.internal.ProductStatus.DELISTED;
import static com.kovil.catalog.internal.ProductStatus.DRAFT;
import static com.kovil.catalog.internal.ProductStatus.LIVE;
import static com.kovil.catalog.internal.ProductStatus.PAUSED;
import static com.kovil.catalog.internal.ProductStatus.PENDING_REVIEW;
import static com.kovil.catalog.internal.ProductStatus.REJECTED;
import static com.kovil.catalog.internal.ProductStatus.TAKEN_DOWN;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.web.ApiException;
import org.junit.jupiter.api.Test;

class ProductStatusTest {

  @Test
  void submitPathAndResubmitAreLegal() {
    assertThat(DRAFT.moveTo(PENDING_REVIEW)).isEqualTo(PENDING_REVIEW);
    assertThat(REJECTED.moveTo(PENDING_REVIEW)).isEqualTo(PENDING_REVIEW);
    assertThat(PENDING_REVIEW.moveTo(LIVE)).isEqualTo(LIVE);
    assertThat(PENDING_REVIEW.moveTo(REJECTED)).isEqualTo(REJECTED);
  }

  @Test
  void skippingReviewIsIllegal() {
    assertThatThrownBy(() -> DRAFT.moveTo(LIVE)).isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> LIVE.moveTo(PENDING_REVIEW)).isInstanceOf(ApiException.class);
  }

  @Test
  void liveProductsCanBePausedOrTakenDown() {
    assertThat(LIVE.canMoveTo(PAUSED)).isTrue();
    assertThat(PAUSED.canMoveTo(LIVE)).isTrue();
    assertThat(LIVE.canMoveTo(TAKEN_DOWN)).isTrue();
    assertThat(DELISTED.canMoveTo(LIVE)).isFalse();
    assertThat(TAKEN_DOWN.canMoveTo(LIVE)).isFalse();
    assertThat(TAKEN_DOWN.canMoveTo(PENDING_REVIEW)).isTrue();
  }

  @Test
  void onlyDraftRejectedAndTakenDownAreSellerEditable() {
    assertThat(DRAFT.isSellerEditable()).isTrue();
    assertThat(REJECTED.isSellerEditable()).isTrue();
    assertThat(TAKEN_DOWN.isSellerEditable()).isTrue();
    assertThat(PENDING_REVIEW.isSellerEditable()).isFalse();
    assertThat(LIVE.isSellerEditable()).isFalse();
  }
}
