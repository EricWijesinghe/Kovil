package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.order.api.OrderDtos.DeliveryNote;
import com.kovil.shared.web.ApiException;
import java.util.List;
import org.junit.jupiter.api.Test;

class DeliveryMemoTest {

  @Test
  void rendersChipsAndEntranceCodeInKorean() {
    String message =
        DeliveryMemo.render(
            new DeliveryNote(List.of("LEAVE_WITH_SECURITY", "TEXT_INSTEAD_OF_CALL"), "1234*"));

    assertThat(message).isEqualTo("경비실에 맡겨 주세요 / 전화 대신 문자 주세요 / 공동현관 비밀번호 1234*");
  }

  @Test
  void nothingChosenMeansNoMessage() {
    assertThat(DeliveryMemo.render(null)).isNull();
    assertThat(DeliveryMemo.render(new DeliveryNote(List.of(), "  "))).isNull();
  }

  @Test
  void rejectsUnknownChipAndBadEntranceCode() {
    assertThatThrownBy(() -> DeliveryMemo.render(new DeliveryNote(List.of("DROP_TABLE"), null)))
        .isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> DeliveryMemo.render(new DeliveryNote(List.of(), "12 34")))
        .isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> DeliveryMemo.render(new DeliveryNote(List.of(), "1".repeat(21))))
        .isInstanceOf(ApiException.class);
  }
}
