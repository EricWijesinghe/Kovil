package com.kovil.community.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CommunityPoliciesTest {

  @Test
  void prohibitedWordIsFoundCaseInsensitively() {
    assertThat(ProhibitedWordFilter.find("This is a SCAM shop")).contains("scam");
  }

  @Test
  void cleanTextAndNullPassTheFilter() {
    assertThat(ProhibitedWordFilter.find("Love this linen jacket")).isEmpty();
    assertThat(ProhibitedWordFilter.find(null)).isEmpty();
  }

  @Test
  void autoHideTriggersAtExactlyThreeReports() {
    assertThat(ModerationPolicy.shouldAutoHide(2)).isFalse();
    assertThat(ModerationPolicy.shouldAutoHide(3)).isTrue();
    assertThat(ModerationPolicy.shouldAutoHide(4)).isTrue();
  }
}
