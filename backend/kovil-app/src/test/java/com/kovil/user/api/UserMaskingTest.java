package com.kovil.user.api;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class UserMaskingTest {

  @Test
  void emailKeepsOneLetterPerPartAndTheTopLevelDomain() {
    assertThat(UserMasking.maskEmail("alice@example.com")).isEqualTo("a***@e***.com");
    assertThat(UserMasking.maskEmail(null)).isNull();
  }

  @Test
  void phoneKeepsOnlyTheLastFourDigits() {
    assertThat(UserMasking.maskPhone("+821012345678")).isEqualTo("+********5678");
    assertThat(UserMasking.maskPhone("1234")).isEqualTo("****");
    assertThat(UserMasking.maskPhone(null)).isNull();
  }

  @Test
  void nameKeepsTheFirstLetterOfEachWord() {
    assertThat(UserMasking.maskName("Ho-seok Lee")).isEqualTo("H****** L**");
    assertThat(UserMasking.maskName("  Mia  ")).isEqualTo("M**");
  }

  @Test
  void freeTextLosesEmailsAndPhoneNumbers() {
    assertThat(UserMasking.scrubFreeText("call +821012345678 or mia@example.com"))
        .isEqualTo("call +********5678 or m***@e***.com");
    assertThat(UserMasking.scrubFreeText("order 1234 refund")).isEqualTo("order 1234 refund");
  }

  @Test
  void spacedAndDottedPhoneNumbersAreMasked() {
    assertThat(UserMasking.scrubFreeText("010 1234 5678")).isEqualTo("*******5678");
    assertThat(UserMasking.scrubFreeText("+82 10 1234 5678")).isEqualTo("+********5678");
    assertThat(UserMasking.scrubFreeText("010.1234.5678")).isEqualTo("*******5678");
  }

  @Test
  void ticketSubjectIsScrubbedBeforeItIsCut() {
    assertThat(UserMasking.scrubFreeText("mail mia@example.com now"))
        .isEqualTo("mail m***@e***.com now");
  }

  @Test
  void blankAndDegenerateEmailsDoNotThrow() {
    assertThat(UserMasking.maskEmail("a@.com")).isEqualTo("a***@***.com");
    assertThat(UserMasking.maskName("	Ho Lee")).isEqualTo("H* L**");
  }
}
