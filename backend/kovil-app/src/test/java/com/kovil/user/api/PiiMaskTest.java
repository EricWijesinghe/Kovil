package com.kovil.user.api;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PiiMaskTest {

  @Test
  void nameKeepsOnlyTheFirstCharacterOfEachToken() {
    assertThat(PiiMask.name("Minho Kim")).isEqualTo("M** K**");
    assertThat(PiiMask.name("  민호  ")).isEqualTo("민**");
    assertThat(PiiMask.name(null)).isNull();
    assertThat(PiiMask.name(" ")).isNull();
  }

  @Test
  void emailKeepsFirstCharacterAndDomain() {
    assertThat(PiiMask.email("minho@kovil.app")).isEqualTo("m***@kovil.app");
    assertThat(PiiMask.email("@kovil.app")).isEqualTo("***");
    assertThat(PiiMask.email(null)).isNull();
  }

  @Test
  void phoneKeepsLastFourDigitsAndSeparators() {
    assertThat(PiiMask.phone("+821012345678")).isEqualTo("+********5678");
    assertThat(PiiMask.phone("010-1234-5678")).isEqualTo("***-****-5678");
    assertThat(PiiMask.phone(null)).isNull();
  }
}
