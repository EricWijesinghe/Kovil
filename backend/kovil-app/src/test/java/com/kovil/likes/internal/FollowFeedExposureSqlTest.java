package com.kovil.likes.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class FollowFeedExposureSqlTest {

  @Test
  void followedShopFeedExcludesBlockedSellers() {
    assertThat(FollowRepository.feedSql())
        .contains("ts.kind = 'EXPOSURE_BLOCK'")
        .contains("ts.subject_user_id = p.seller_id")
        .doesNotContain("%s");
  }
}
