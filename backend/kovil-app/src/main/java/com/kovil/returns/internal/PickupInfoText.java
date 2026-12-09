package com.kovil.returns.internal;

import com.kovil.address.api.CourierAddressPort.CourierAddress;
import com.kovil.returns.internal.ReturnRepository.PickupSource;

/** Korean text the seller pastes into the courier's collection form. Blank fields print as "-". */
final class PickupInfoText {

  private static final String BLANK = "-";

  private PickupInfoText() {}

  static String render(CourierAddress to, PickupSource src) {
    return String.join(
        "\n",
        "[반품 수거 정보]",
        "원 배송 송장번호: " + or(src.carrierCode()) + " " + or(src.trackingNo()),
        "수령인: " + or(to.recipient()),
        "연락처: " + or(to.phone()),
        "주소: " + or(to.postalCode()) + " " + or(to.roadAddress()) + " " + or(to.detail()),
        "반품 메모: " + or(src.reasonNote()),
        "상품: "
            + or(src.productTitle())
            + " / "
            + or(src.size())
            + " / "
            + or(src.color())
            + " x "
            + src.qty());
  }

  private static String or(String value) {
    return value == null || value.isBlank() ? BLANK : value.strip();
  }
}
