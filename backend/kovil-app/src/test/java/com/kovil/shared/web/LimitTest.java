package com.kovil.shared.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class LimitTest {

  @Test
  void missingLimitUsesDefault() {
    assertThat(Limit.clamp(null)).isEqualTo(Limit.DEFAULT);
  }

  @Test
  void clampsToRange() {
    assertThat(Limit.clamp(0)).isEqualTo(Limit.MIN);
    assertThat(Limit.clamp(-5)).isEqualTo(Limit.MIN);
    assertThat(Limit.clamp(500)).isEqualTo(Limit.MAX);
    assertThat(Limit.clamp(50)).isEqualTo(50);
  }
}
