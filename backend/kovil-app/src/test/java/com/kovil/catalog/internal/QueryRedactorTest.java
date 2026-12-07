package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class QueryRedactorTest {

  @Test
  void masksEmailPhoneAndCardLikeDigits() {
    String raw = "kim@example.com, 010-1234-5678, card 4111 1111 1111 1111, tel 02 123 4567";

    String out = QueryRedactor.redact(raw);

    assertThat(out).doesNotContain("kim@example.com", "1234-5678", "4111", "123 4567");
    assertThat(out).isEqualTo("[redacted], [redacted], card [redacted], tel [redacted]");
  }

  @Test
  void masksResidentRegistrationNumber() {
    assertThat(QueryRedactor.redact("900101-1234567")).isEqualTo(QueryRedactor.MASK);
  }

  @Test
  void leavesPlainMultilingualQueriesUntouched() {
    assertThat(QueryRedactor.redact("검정 후드티")).isEqualTo("검정 후드티");
    assertThat(QueryRedactor.redact("áo khoác 2024")).isEqualTo("áo khoác 2024");
    assertThat(QueryRedactor.redact("黑色卫衣")).isEqualTo("黑色卫衣");
  }

  @Test
  void nullStaysNull() {
    assertThat(QueryRedactor.redact(null)).isNull();
  }
}
