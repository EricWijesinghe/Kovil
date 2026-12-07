package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PiiRedactorTest {

  private final PiiRedactor redactor = new PiiRedactor();

  @Test
  void masksEmailPhoneAndResidentNumber() {
    String out =
        redactor.redact("연락 seller@example.com 010-1234-5678 주민 900101-1234567 linen shirt");

    assertThat(out).doesNotContain("seller@example.com", "010-1234-5678", "900101-1234567");
    assertThat(out).contains("linen shirt");
  }

  @Test
  void nullBecomesEmpty() {
    assertThat(redactor.redact(null)).isEmpty();
  }
}
