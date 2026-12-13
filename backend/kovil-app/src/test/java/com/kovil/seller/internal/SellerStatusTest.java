package com.kovil.seller.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.seller.api.SellerDtos.SellerStatus;
import org.junit.jupiter.api.Test;

class SellerStatusTest {

  @Test
  void suspensionWinsOverRestriction() {
    assertThat(SellerService.statusOf(true, true)).isEqualTo(SellerStatus.SUSPENDED);
    assertThat(SellerService.statusOf(true, false)).isEqualTo(SellerStatus.SUSPENDED);
  }

  @Test
  void restrictionAloneIsRestrictedAndNeitherIsActive() {
    assertThat(SellerService.statusOf(false, true)).isEqualTo(SellerStatus.RESTRICTED);
    assertThat(SellerService.statusOf(false, false)).isEqualTo(SellerStatus.ACTIVE);
  }

  @Test
  void whereClauseIsEmptyForAllAndExcludesSuspendedFromActive() {
    assertThat(SellerRepository.statusClause(null)).isEmpty();
    assertThat(SellerRepository.statusClause(SellerStatus.ACTIVE))
        .contains("NOT ")
        .contains("EXISTS");
  }
}
