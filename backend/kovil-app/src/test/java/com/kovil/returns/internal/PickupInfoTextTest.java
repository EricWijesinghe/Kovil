package com.kovil.returns.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.address.api.CourierAddressPort.CourierAddress;
import com.kovil.returns.internal.ReturnRepository.PickupSource;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PickupInfoTextTest {

  @Test
  void rendersEveryFieldInKoreanBlock() {
    // Arrange
    CourierAddress to =
        new CourierAddress("홍길동", "010-1234-5678", "06234", "서울특별시 강남구 테헤란로 1", "101동 202호");
    PickupSource src =
        new PickupSource(
            UUID.randomUUID(),
            3_000L,
            "CJ_LOGISTICS",
            "1234567890",
            "사이즈가 작아요",
            "린넨 셔츠",
            "M",
            "아이보리",
            2);

    // Act
    String text = PickupInfoText.render(to, src);

    // Assert
    assertThat(text)
        .isEqualTo(
            String.join(
                "\n",
                "[반품 수거 정보]",
                "원 배송 송장번호: CJ_LOGISTICS 1234567890",
                "수령인: 홍길동",
                "연락처: 010-1234-5678",
                "주소: 06234 서울특별시 강남구 테헤란로 1 101동 202호",
                "반품 메모: 사이즈가 작아요",
                "상품: 린넨 셔츠 / M / 아이보리 x 2"));
  }

  @Test
  void printsDashForBlankFieldsIncludingForeignAddressWithoutRoad() {
    // Arrange: foreign address has no Korean road address; no waybill yet; no memo.
    CourierAddress to = new CourierAddress("Jane", "+1 555", "", "", "");
    PickupSource src =
        new PickupSource(UUID.randomUUID(), 0L, null, " ", "", "Tee", "S", "Black", 1);

    // Act
    String text = PickupInfoText.render(to, src);

    // Assert
    assertThat(text)
        .contains("원 배송 송장번호: - -")
        .contains("주소: - - -")
        .contains("반품 메모: -")
        .contains("상품: Tee / S / Black x 1");
  }
}
