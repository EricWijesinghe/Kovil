package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.integration.carrier.api.CarrierTrackingPort;
import com.kovil.integration.carrier.api.CarrierUnavailableException;
import com.kovil.integration.carrier.api.TrackingSnapshot;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ShipmentGateTest {

  private static final UUID ORDER = UUID.randomUUID();

  private final OrderRepository repo = mock(OrderRepository.class);
  private final CarrierTrackingPort tracking = mock(CarrierTrackingPort.class);
  private final ShipmentGate gate = new ShipmentGate(repo, tracking);

  @Test
  void acceptsKnownCarrierWithFreshNumberAndReturnsEnumName() {
    when(repo.trackingTakenElsewhere("CJ_LOGISTICS", "689312045521", ORDER)).thenReturn(false);
    when(tracking.track(CarrierCode.CJ_LOGISTICS, "689312045521"))
        .thenReturn(new TrackingSnapshot(null, null));

    String carrier = gate.check(ORDER, "CJ_LOGISTICS", "689312045521");

    assertThat(carrier).isEqualTo("CJ_LOGISTICS");
  }

  @Test
  void rejectsUnknownCarrierBeforeAnyLookup() {
    assertThatThrownBy(() -> gate.check(ORDER, "NOPE", "689312045521"))
        .isInstanceOf(ApiException.class)
        .extracting("code")
        .isEqualTo(ErrorCode.VALIDATION_FAILED);
    verifyNoInteractions(tracking);
  }

  @Test
  void rejectsMalformedNumber() {
    assertThatThrownBy(() -> gate.check(ORDER, "HANJIN", "12"))
        .isInstanceOf(ApiException.class)
        .extracting("code")
        .isEqualTo(ErrorCode.VALIDATION_FAILED);
    verifyNoInteractions(tracking);
  }

  @Test
  void rejectsNumberAlreadyUsedByAnotherSellerOrder() {
    when(repo.trackingTakenElsewhere(eq("HANJIN"), eq("512003318842"), any())).thenReturn(true);

    assertThatThrownBy(() -> gate.check(ORDER, "HANJIN", "512003318842"))
        .isInstanceOf(ApiException.class)
        .extracting("code")
        .isEqualTo(ErrorCode.TRACKING_DUPLICATE);
    verifyNoInteractions(tracking);
  }

  @Test
  void rejectsWhenCarrierLookupFails() {
    when(repo.trackingTakenElsewhere(any(), any(), any())).thenReturn(false);
    when(tracking.track(CarrierCode.LOTTE, "9999999"))
        .thenThrow(new CarrierUnavailableException("down", null));

    assertThatThrownBy(() -> gate.check(ORDER, "LOTTE", "9999999"))
        .isInstanceOf(ApiException.class)
        .extracting("code")
        .isEqualTo(ErrorCode.TRACKING_LOOKUP_FAILED);
  }
}
