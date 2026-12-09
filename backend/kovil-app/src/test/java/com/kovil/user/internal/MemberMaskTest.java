package com.kovil.user.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class MemberMaskTest {

  @Test
  void masksEachNameWordKeepingInitial() {
    assertThat(MemberMask.name("Mia Tran")).isEqualTo("M** T***");
  }

  @Test
  void nullAndBlankNamesStayNull() {
    assertThat(MemberMask.name(null)).isNull();
    assertThat(MemberMask.name("  ")).isNull();
  }

  @Test
  void keepsTwoLocalCharactersOfEmail() {
    assertThat(MemberMask.email("mia@gmail.com")).isEqualTo("mi••••@gmail.com");
  }

  @Test
  void shortLocalPartStillHidesEverything() {
    assertThat(MemberMask.email("m@x.kr")).isEqualTo("m••••@x.kr");
  }

  @Test
  void maskedEmailWithoutAtIsFullyHidden() {
    assertThat(MemberMask.email("broken")).isEqualTo("••••");
  }

  @Test
  void phoneKeepsLastFourDigitsAndSeparators() {
    assertThat(MemberMask.phone("010-1234-5678")).isEqualTo("•••-••••-5678");
    assertThat(MemberMask.phone("+82 10 1234 5678")).isEqualTo("+•• •• •••• 5678");
  }

  @Test
  void nullContactsStayNull() {
    assertThat(MemberMask.email(null)).isNull();
    assertThat(MemberMask.phone(null)).isNull();
  }
}
