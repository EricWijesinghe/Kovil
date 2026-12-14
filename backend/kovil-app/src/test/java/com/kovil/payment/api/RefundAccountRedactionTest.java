package com.kovil.payment.api;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RefundAccountRedactionTest {

  @Test
  void toStringNeverPrintsTheAccountNumberOrHolder() {
    String text = new RefundAccount("088", "110123456789", "Hong Gildong").toString();

    assertThat(text).doesNotContain("110123456789").doesNotContain("Hong").contains("088");
  }
}
