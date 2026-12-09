package com.kovil.recs.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.web.ApiException;
import org.junit.jupiter.api.Test;

class RecoWeightsTest {

  @Test
  void defaultsAreValid() {
    assertThat(RecoWeights.DEFAULT.validated()).isEqualTo(RecoWeights.DEFAULT);
  }

  @Test
  void weightsMustSumToOne() {
    RecoWeights off = new RecoWeights(0.5, 0.2, 0.2, 0.2, 5, 7);

    assertThatThrownBy(off::validated)
        .isInstanceOf(ApiException.class)
        .hasMessageContaining("sum to 1");
  }

  @Test
  void eachWeightStaysWithinZeroAndOne() {
    RecoWeights negative = new RecoWeights(-0.2, 0.6, 0.3, 0.3, 5, 7);

    assertThatThrownBy(negative::validated).isInstanceOf(ApiException.class);
  }

  @Test
  void exploreRatioAndExposureDaysHaveBounds() {
    assertThatThrownBy(() -> new RecoWeights(0.4, 0.2, 0.2, 0.2, 1, 7).validated())
        .isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> new RecoWeights(0.4, 0.2, 0.2, 0.2, 5, 31).validated())
        .isInstanceOf(ApiException.class);
    assertThat(new RecoWeights(0.25, 0.25, 0.25, 0.25, 20, 30).validated().exploreEvery())
        .isEqualTo(20);
  }
}
