package com.kovil.seller.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.seller.api.SellerDtos.SellerStatus;
import com.kovil.shared.web.ApiException;
import org.junit.jupiter.api.Test;

class AdminSellerStatusParamTest {

  @Test
  void absentStatusListsEverySeller() {
    assertThat(AdminSellerController.parseStatus(null)).isNull();
    assertThat(AdminSellerController.parseStatus(" ")).isNull();
  }

  @Test
  void knownStatusesParse() {
    assertThat(AdminSellerController.parseStatus("RESTRICTED")).isEqualTo(SellerStatus.RESTRICTED);
    assertThat(AdminSellerController.parseStatus("SUSPENDED")).isEqualTo(SellerStatus.SUSPENDED);
  }

  @Test
  void unknownStatusIsRefused() {
    assertThatThrownBy(() -> AdminSellerController.parseStatus("BANNED"))
        .isInstanceOf(ApiException.class);
  }
}
