package com.kovil.sellerassist.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PiiRedactorTest {

  @Test
  void masksPhoneEmailResidentNumberAndCard() {
    String out =
        PiiRedactor.redact(
            "call 010-1234-5678 or a@b.co, rrn 900101-1234567, card 4111 1111 1111 1111");

    assertThat(out).doesNotContain("1234-5678", "a@b.co", "900101", "4111");
    assertThat(out).contains("[REDACTED]");
  }

  @Test
  void leavesPlainAttributesAndNullUntouched() {
    assertThat(PiiRedactor.redact("Cotton tee, size M")).isEqualTo("Cotton tee, size M");
    assertThat(PiiRedactor.redact(null)).isNull();
  }
}
