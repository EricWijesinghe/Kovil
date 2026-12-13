package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.order.internal.OrderRows.PackingKey;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CombinedPackingTest {

  private static final UUID ADDRESS = UUID.fromString("00000000-0000-7000-8000-000000000001");
  private static final UUID OTHER_ADDRESS = UUID.fromString("00000000-0000-7000-8000-000000000002");

  @Test
  void noOtherGroupsIsAllowed() {
    assertThatCode(() -> CombinedPacking.require(new PackingKey(1L, ADDRESS), List.of()))
        .doesNotThrowAnyException();
  }

  @Test
  void sameBuyerAndAddressIsAllowed() {
    List<PackingKey> others = List.of(new PackingKey(1L, ADDRESS), new PackingKey(1L, ADDRESS));
    assertThatCode(() -> CombinedPacking.require(new PackingKey(1L, ADDRESS), others))
        .doesNotThrowAnyException();
  }

  @Test
  void otherBuyerIsRejectedAsTrackingNumberInUse() {
    List<PackingKey> others = List.of(new PackingKey(2L, ADDRESS));
    assertThatThrownBy(() -> CombinedPacking.require(new PackingKey(1L, ADDRESS), others))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.TRACKING_NO_IN_USE));
  }

  @Test
  void otherAddressIsRejected() {
    List<PackingKey> others = List.of(new PackingKey(1L, OTHER_ADDRESS));
    assertThatThrownBy(() -> CombinedPacking.require(new PackingKey(1L, ADDRESS), others))
        .isInstanceOf(ApiException.class);
  }
}
