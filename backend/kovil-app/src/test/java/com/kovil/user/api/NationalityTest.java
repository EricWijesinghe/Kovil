package com.kovil.user.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.web.ApiException;
import org.junit.jupiter.api.Test;

class NationalityTest {

  @Test
  void blankClearsAndKnownCodesNormalizeToUpperCase() {
    assertThat(Nationality.normalize(null)).isNull();
    assertThat(Nationality.normalize("  ")).isNull();
    assertThat(Nationality.normalize(" vn ")).isEqualTo("VN");
  }

  @Test
  void unknownCodeIsRejected() {
    assertThatThrownBy(() -> Nationality.normalize("XX")).isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> Nationality.normalize("VNM")).isInstanceOf(ApiException.class);
  }
}
