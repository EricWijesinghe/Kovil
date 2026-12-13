package com.kovil.trust.api;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ExposureBlockTest {

  @Test
  void predicateExcludesSellersWithActiveUnexpiredBlock() {
    String sql = ExposureBlock.sellerNotBlocked("p");

    assertThat(sql)
        .startsWith("NOT EXISTS (SELECT 1 FROM trust_sanction ts")
        .contains("ts.subject_type = 'USER'")
        .contains("ts.subject_user_id = p.seller_id")
        .contains("ts.kind = 'EXPOSURE_BLOCK'")
        .contains("ts.status = 'ACTIVE'")
        .contains("ts.expires_at > now()");
  }

  @Test
  void aliasIsUsedForSellerColumn() {
    assertThat(ExposureBlock.sellerNotBlocked("prod"))
        .contains("ts.subject_user_id = prod.seller_id");
  }
}
