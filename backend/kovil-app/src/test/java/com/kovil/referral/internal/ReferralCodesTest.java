package com.kovil.referral.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ReferralCodesTest {

  @Test
  void generatesEightCharCodesFromTheUnambiguousAlphabet() {
    for (int i = 0; i < 50; i++) {
      String code = ReferralCodes.generate();
      assertThat(code).hasSize(ReferralCodes.LENGTH).matches("[A-HJ-KM-NP-Z2-9]{8}");
    }
  }

  @Test
  void parsesBareCodeQueryLinkAndPathLink() {
    assertThat(ReferralCodes.parse(" abcd2345 ")).contains("ABCD2345");
    assertThat(ReferralCodes.parse("https://kovil.kr/signup?ref=ABCD2345&utm=x"))
        .contains("ABCD2345");
    assertThat(ReferralCodes.parse("https://kovil.kr/r/ABCD2345")).contains("ABCD2345");
  }

  @Test
  void rejectsMalformedValues() {
    assertThat(ReferralCodes.parse(null)).isEmpty();
    assertThat(ReferralCodes.parse("ABC")).isEmpty();
    assertThat(ReferralCodes.parse("ABCD0000")).isEmpty();
    assertThat(ReferralCodes.parse("ABCD234!")).isEmpty();
  }
}
