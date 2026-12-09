package com.kovil.shipping.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.integration.carrier.api.CarrierTrackingPort;
import com.kovil.integration.carrier.api.CarrierUnavailableException;
import com.kovil.order.api.TrackingNumberCheck.TrackingLookup;
import org.junit.jupiter.api.Test;

class CarrierTrackingCheckTest {

  private final CarrierTrackingPort carriers = mock(CarrierTrackingPort.class);
  private final CarrierTrackingCheck check = new CarrierTrackingCheck(carriers);

  @Test
  void knownWaybillIsFound() {
    when(carriers.exists(CarrierCode.CJ_LOGISTICS, "1234-5678")).thenReturn(true);
    assertThat(check.lookup("CJ_LOGISTICS", "1234-5678")).isEqualTo(TrackingLookup.FOUND);
  }

  @Test
  void unknownWaybillIsNotFound() {
    when(carriers.exists(CarrierCode.HANJIN, "0012")).thenReturn(false);
    assertThat(check.lookup("HANJIN", "0012")).isEqualTo(TrackingLookup.NOT_FOUND);
  }

  @Test
  void failedLookupIsUnavailable() {
    when(carriers.exists(CarrierCode.LOTTE, "9999"))
        .thenThrow(new CarrierUnavailableException("down", null));
    assertThat(check.lookup("LOTTE", "9999")).isEqualTo(TrackingLookup.UNAVAILABLE);
  }

  @Test
  void unknownCarrierCodeIsUnsupported() {
    assertThat(check.lookup("CJ", "1234")).isEqualTo(TrackingLookup.UNSUPPORTED_CARRIER);
  }
}
