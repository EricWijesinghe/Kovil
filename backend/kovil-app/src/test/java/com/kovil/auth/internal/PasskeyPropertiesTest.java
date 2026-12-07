package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class PasskeyPropertiesTest {

  @Test
  void disabledNeedsNoRpConfig() {
    PasskeyProperties props = new PasskeyProperties(false, null, null);
    assertThat(props.enabled()).isFalse();
    assertThat(props.origins()).isEmpty();
  }

  @Test
  void enabledWithoutRpIdFailsAtStartup() {
    assertThatThrownBy(() -> new PasskeyProperties(true, " ", List.of("https://x.test")))
        .isInstanceOf(IllegalStateException.class);
  }

  @Test
  void enabledWithOnlyBlankOriginsFailsAtStartup() {
    assertThatThrownBy(() -> new PasskeyProperties(true, "x.test", Arrays.asList("", " ")))
        .isInstanceOf(IllegalStateException.class);
  }
}
