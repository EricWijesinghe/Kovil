package com.kovil.integration.toss;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class TossPropertiesTest {

  @Test
  void rejectsValueThatIsNotATossSecretKey() {
    assertThatThrownBy(() -> new TossProperties(null, "sk_not_toss", null, null, null))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void acceptsTestSecretKeyAndAppliesDefaults() {
    TossProperties props = new TossProperties(null, "test_sk_abc", null, null, null);

    assertThat(props.baseUrl()).isEqualTo("https://api.tosspayments.com");
    assertThat(props.webhookSecret()).isEmpty();
    assertThat(props.readTimeout().getSeconds()).isEqualTo(10);
  }

  @Test
  void emptySecretIsAllowedForLocalRuns() {
    assertThat(new TossProperties(null, "", null, null, null).secretKey()).isEmpty();
  }
}
