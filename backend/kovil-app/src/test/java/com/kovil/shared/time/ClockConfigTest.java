package com.kovil.shared.time;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import org.junit.jupiter.api.Test;

class ClockConfigTest {

  @Test
  void providesUtcSystemClock() {
    Clock clock = new ClockConfig().clock();

    assertThat(clock.getZone().getId()).isEqualTo("Z");
  }
}
