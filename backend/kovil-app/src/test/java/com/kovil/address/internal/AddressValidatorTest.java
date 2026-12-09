package com.kovil.address.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.address.api.AddressDtos;
import com.kovil.address.api.AddressDtos.AddressRequest;
import com.kovil.address.api.AddressLang;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class AddressValidatorTest {

  @Test
  void krRequiresFiveDigitPostalAndKoreanRoad() {
    assertThatThrownBy(() -> AddressValidator.checkAddress(request("KR", "0620", "road")))
        .isInstanceOf(ApiException.class)
        .hasFieldOrPropertyWithValue("code", ErrorCode.VALIDATION_FAILED);
    assertThatThrownBy(() -> AddressValidator.checkAddress(request("KR", "06200", " ")))
        .isInstanceOf(ApiException.class);
    AddressValidator.checkAddress(request("KR", "06200", "road"));
  }

  @Test
  void foreignRequiresEnglishRoad() {
    assertThatThrownBy(() -> AddressValidator.checkAddress(request("US", "10001", null)))
        .isInstanceOf(ApiException.class);
    AddressValidator.checkAddress(request("US", "10001", null, "5 Main St"));
  }

  @Test
  void phoneAcceptsKoreanMobileAndForeignE164() {
    assertThat(Pattern.matches(AddressDtos.PHONE_REGEX, "+821012345678")).isTrue();
    assertThat(Pattern.matches(AddressDtos.PHONE_REGEX, "01012345678")).isTrue();
    assertThat(Pattern.matches(AddressDtos.PHONE_REGEX, "+14155550100")).isTrue();
    assertThat(Pattern.matches(AddressDtos.PHONE_REGEX, "+1 415 555 0100")).isFalse();
    assertThat(Pattern.matches(AddressDtos.PHONE_REGEX, "02-123-4567")).isFalse();
  }

  @Test
  void keywordIsTrimmedAndBounded() {
    assertThat(AddressValidator.keyword("  테헤란  ")).isEqualTo("테헤란");
    assertThatThrownBy(() -> AddressValidator.keyword(" a ")).isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> AddressValidator.keyword(null)).isInstanceOf(ApiException.class);
  }

  @Test
  void langIsCaseInsensitiveAndRejectsOthers() {
    assertThat(AddressValidator.lang("en")).isEqualTo(AddressLang.EN);
    assertThatThrownBy(() -> AddressValidator.lang("fr")).isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> AddressValidator.lang(null)).isInstanceOf(ApiException.class);
  }

  @Test
  void pagingBoundsAreInclusive() {
    AddressValidator.checkPaging(1, 1);
    AddressValidator.checkPaging(100, 20);
    assertThatThrownBy(() -> AddressValidator.checkPaging(0, 10)).isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> AddressValidator.checkPaging(1, 21)).isInstanceOf(ApiException.class);
  }

  private static AddressRequest request(String country, String postal, String roadKo) {
    return request(country, postal, roadKo, null);
  }

  private static AddressRequest request(String country, String postal, String roadKo, String en) {
    return new AddressRequest("홍길동", "+821012345678", country, postal, roadKo, en, "101호", false);
  }
}
