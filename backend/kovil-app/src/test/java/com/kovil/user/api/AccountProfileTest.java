package com.kovil.user.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.user.api.UserDtos.AccountProfile;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class AccountProfileTest {

  @Nested
  class SignUpMethod {

    @Test
    void kakaoLinkWinsOverEmail() {
      assertThat(AccountProfile.signUpMethod(true, true)).isEqualTo("KAKAO");
    }

    @Test
    void emailWhenNoKakaoLink() {
      assertThat(AccountProfile.signUpMethod(false, true)).isEqualTo("EMAIL");
    }

    @Test
    void phoneOnlyAccount() {
      assertThat(AccountProfile.signUpMethod(false, false)).isEqualTo("PHONE");
    }
  }

  @Nested
  class MaskPhone {

    @Test
    void keepsOnlyLastFourDigitsAndSeparators() {
      assertThat(AccountProfile.maskPhone("010-1234-5678")).isEqualTo("***-****-5678");
    }

    @Test
    void internationalFormatKeepsPlusAndSpaces() {
      assertThat(AccountProfile.maskPhone("+82 10 1234 5678")).isEqualTo("+** ** **** 5678");
    }

    @Test
    void nullWhenNoPhoneOnFile() {
      assertThat(AccountProfile.maskPhone(null)).isNull();
    }
  }
}
