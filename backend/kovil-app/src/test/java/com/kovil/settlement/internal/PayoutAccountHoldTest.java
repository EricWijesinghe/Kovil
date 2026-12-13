package com.kovil.settlement.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class PayoutAccountHoldTest {

  private static final Instant SET_AT = Instant.parse("2026-12-14T00:00:00Z");

  @Test
  void defaultKeepsTheTwentyFourHourHold() {
    PayoutAccountHold hold = new PayoutAccountHold(false, new MockEnvironment());

    assertThat(hold.elapsed(SET_AT, SET_AT.plus(Duration.ofHours(23)))).isFalse();
    assertThat(hold.elapsed(SET_AT, SET_AT.plus(Duration.ofHours(24)))).isTrue();
    assertThat(hold.until(SET_AT)).isEqualTo(SET_AT.plus(Duration.ofHours(24)));
  }

  @Test
  void testSwitchSkipsTheHoldOutsideProd() {
    MockEnvironment stg = new MockEnvironment();
    stg.setActiveProfiles("stg");
    PayoutAccountHold hold = new PayoutAccountHold(true, stg);

    assertThat(hold.elapsed(SET_AT, SET_AT)).isTrue();
    assertThat(hold.until(SET_AT)).isEqualTo(SET_AT);
  }

  @Test
  void testSwitchRefusesToStartInProd() {
    MockEnvironment prod = new MockEnvironment();
    prod.setActiveProfiles("prod");

    assertThatThrownBy(() -> new PayoutAccountHold(true, prod))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("prod");
  }

  @Test
  void testSwitchRefusesUatAndUnnamedProfiles() {
    MockEnvironment uat = new MockEnvironment();
    uat.setActiveProfiles("uat");

    assertThatThrownBy(() -> new PayoutAccountHold(true, uat))
        .isInstanceOf(IllegalStateException.class);
    assertThatThrownBy(() -> new PayoutAccountHold(true, new MockEnvironment()))
        .isInstanceOf(IllegalStateException.class);
  }

  @Test
  void prodWithoutTheSwitchStarts() {
    MockEnvironment prod = new MockEnvironment();
    prod.setActiveProfiles("prod");

    assertThat(new PayoutAccountHold(false, prod).elapsed(SET_AT, SET_AT)).isFalse();
  }
}
