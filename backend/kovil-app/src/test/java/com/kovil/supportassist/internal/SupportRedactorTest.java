package com.kovil.supportassist.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SupportRedactorTest {

  @Test
  void masksPhoneEmailResidentNumberAndCardDigits() {
    String redacted =
        SupportRedactor.redact(
            "call 010-1234-5678 or a@b.co, rrn 900101-1234567, card 4111 1111 1111 1111");

    assertThat(redacted).doesNotContain("1234-5678", "a@b.co", "900101", "4111");
    assertThat(redacted).contains(SupportRedactor.MASK);
  }

  @Test
  void leavesPlainQuestionUntouched() {
    String question = "배송은 얼마나 걸리나요";

    assertThat(SupportRedactor.redact(question)).isEqualTo(question);
  }
}
