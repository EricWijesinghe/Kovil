package com.kovil.community.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CommunityExposureSqlTest {

  @Test
  void postProductTagsExcludeBlockedSellers() {
    assertThat(CommunityRepository.productTagSql())
        .contains("ts.kind = 'EXPOSURE_BLOCK'")
        .contains("ts.subject_user_id = pr.seller_id");
  }
}
