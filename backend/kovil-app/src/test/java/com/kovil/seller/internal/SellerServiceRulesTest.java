package com.kovil.seller.internal;

import static com.kovil.seller.internal.SellerApplicationStatus.APPROVED;
import static com.kovil.seller.internal.SellerApplicationStatus.REJECTED;
import static com.kovil.seller.internal.SellerApplicationStatus.REQUESTED;
import static com.kovil.seller.internal.SellerApplicationStatus.VERIFYING;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.web.ApiException;
import org.junit.jupiter.api.Test;

class SellerServiceRulesTest {

  @Test
  void approveFromRequestedPassesThroughVerifying() {
    assertThat(SellerService.decide(REQUESTED, APPROVED)).isEqualTo(APPROVED);
    assertThat(SellerService.decide(VERIFYING, REJECTED)).isEqualTo(REJECTED);
  }

  @Test
  void decidingAnAlreadyDecidedApplicationIsRejected() {
    assertThatThrownBy(() -> SellerService.decide(APPROVED, APPROVED))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void rejectWithoutReasonIsInvalid() {
    assertThat(SellerService.requireReason("  Missing registration  "))
        .isEqualTo("Missing registration");
    assertThatThrownBy(() -> SellerService.requireReason(null)).isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> SellerService.requireReason("   ")).isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> SellerService.requireReason("x".repeat(501)))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void maskKeepsLastFourOnly() {
    assertThat(SellerService.mask("1248100998")).isEqualTo("******0998");
    assertThat(SellerService.mask("12")).isEqualTo("******12");
  }
}
