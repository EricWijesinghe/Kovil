package com.kovil.fraud.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PiiRedactorTest {

  @Test
  void masksEmailPhoneRrnAndCard() {
    String raw =
        "buyer a.b@example.com phone 010-1234-5678 rrn 900101-1234567 card 4111 1111 1111 1111";

    String out = PiiRedactor.redact(raw);

    assertThat(out).doesNotContain("example.com", "1234-5678", "900101", "4111");
    assertThat(out).contains("[EMAIL]", "[PHONE]", "[RRN]", "[CARD]");
  }

  @Test
  void leavesAggregateTextUntouched() {
    String raw = "Orders placed 12, paid 9, paid GMV KRW 480000.";

    assertThat(PiiRedactor.redact(raw)).isEqualTo(raw);
  }
}
