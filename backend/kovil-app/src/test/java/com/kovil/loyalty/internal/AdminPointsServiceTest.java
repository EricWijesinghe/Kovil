package com.kovil.loyalty.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.web.ApiException;
import org.junit.jupiter.api.Test;

class AdminPointsServiceTest {

  @Test
  void sourceKeyScopesTheCallerKeyToOneOperation() {
    assertThat(AdminPointsService.sourceKey("admin-grant", "k-1"))
        .isEqualTo("admin-grant:k-1")
        .isNotEqualTo(AdminPointsService.sourceKey("admin-reclaim", "k-1"));
  }

  @Test
  void sourceKeyRejectsMissingOrOversizedKeys() {
    assertThatThrownBy(() -> AdminPointsService.sourceKey("admin-grant", null))
        .isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> AdminPointsService.sourceKey("admin-grant", " "))
        .isInstanceOf(ApiException.class);
    String tooLong = "x".repeat(AdminPointsService.MAX_KEY_LENGTH + 1);
    assertThatThrownBy(() -> AdminPointsService.sourceKey("admin-grant", tooLong))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void amountMustBePositiveAndWithinCap() {
    AdminPointsService.requireAmount(1L);
    AdminPointsService.requireAmount(LoyaltyPolicy.MAX_ADJUST_POINTS);
    assertThatThrownBy(() -> AdminPointsService.requireAmount(0L)).isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> AdminPointsService.requireAmount(LoyaltyPolicy.MAX_ADJUST_POINTS + 1))
        .isInstanceOf(ApiException.class);
  }
}
