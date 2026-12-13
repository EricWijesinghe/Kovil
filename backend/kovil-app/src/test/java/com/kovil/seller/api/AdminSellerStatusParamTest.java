package com.kovil.seller.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.seller.api.SellerDtos.SellerStatus;
import com.kovil.shared.web.ApiException;
import org.junit.jupiter.api.Test;

class AdminSellerStatusParamTest {

  @Test
  void absentStatusListsEverySeller() {
    assertThat(SellerStatusParam.parse(null)).isNull();
    assertThat(SellerStatusParam.parse(" ")).isNull();
  }

  @Test
  void knownStatusesParse() {
    assertThat(SellerStatusParam.parse("RESTRICTED")).isEqualTo(SellerStatus.RESTRICTED);
    assertThat(SellerStatusParam.parse("SUSPENDED")).isEqualTo(SellerStatus.SUSPENDED);
  }

  @Test
  void unknownStatusIsRefused() {
    assertThatThrownBy(() -> SellerStatusParam.parse("BANNED")).isInstanceOf(ApiException.class);
  }
}
