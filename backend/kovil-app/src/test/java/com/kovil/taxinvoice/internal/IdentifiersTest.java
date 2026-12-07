package com.kovil.taxinvoice.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class IdentifiersTest {

  @Test
  void normalizesBrnAndRejectsWrongLength() {
    assertThat(Identifiers.brn("123-45-67890")).isEqualTo("1234567890");
    assertThat(Identifiers.brn("12345")).isNull();
    assertThat(Identifiers.brn(null)).isNull();
  }

  @Test
  void checksIdentityByPurpose() {
    assertThat(Identifiers.validIdentity(Identifiers.INCOME_DEDUCTION, "01012345678")).isTrue();
    assertThat(Identifiers.validIdentity(Identifiers.INCOME_DEDUCTION, "1234567890")).isFalse();
    assertThat(Identifiers.validIdentity(Identifiers.EXPENSE_PROOF, "1234567890")).isTrue();
    assertThat(Identifiers.validIdentity(Identifiers.EXPENSE_PROOF, "01012345678")).isFalse();
  }

  @Test
  void masksAllButLastFour() {
    assertThat(Identifiers.mask("01012345678")).isEqualTo("*******5678");
  }

  @Test
  void masksShortValuesWithoutFailing() {
    assertThat(Identifiers.mask("123")).isEqualTo("***");
  }
}
