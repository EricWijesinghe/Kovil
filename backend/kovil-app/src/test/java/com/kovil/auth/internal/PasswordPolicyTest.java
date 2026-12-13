package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PasswordPolicyTest {

  @Test
  void eightCharactersWithLettersAndNumbersPass() {
    assertThatCode(() -> PasswordPolicy.requireStrong("abcdef12")).doesNotThrowAnyException();
  }

  @Test
  void nonAsciiLettersCountAsLetters() {
    assertThatCode(() -> PasswordPolicy.requireStrong("비밀번호1234")).doesNotThrowAnyException();
  }

  @ParameterizedTest
  @ValueSource(strings = {"abcde12", "abcdefgh", "12345678", "        ", "!!!!!!!!1"})
  void shortOrSingleClassPasswordsAreRejected(String password) {
    assertThatThrownBy(() -> PasswordPolicy.requireStrong(password))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.PASSWORD_WEAK));
  }
}
