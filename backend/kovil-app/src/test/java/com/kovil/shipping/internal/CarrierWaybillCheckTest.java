package com.kovil.shipping.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.integration.carrier.api.CarrierTrackingPort;
import com.kovil.integration.carrier.api.CarrierUnavailableException;
import com.kovil.order.api.WaybillCheck.TrackingLookup;
import org.junit.jupiter.api.Test;

class CarrierWaybillCheckTest {

  private final CarrierTrackingPort carriers = mock(CarrierTrackingPort.class);
  private final CarrierWaybillCheck check = new CarrierWaybillCheck(carriers);

  @Test
  void aliasResolvesToTheStoredEnumName() {
    assertThat(check.carrierCode("cj")).contains("CJ_LOGISTICS");
    assertThat(check.carrierCode("hanjin")).contains("HANJIN");
  }

  @Test
  void unknownCarrierIsEmpty() {
    assertThat(check.carrierCode("CJ_EXPRESS")).isEmpty();
  }

  @Test
  void knownWaybillIsFound() {
    when(carriers.exists(CarrierCode.CJ_LOGISTICS, "1234-5678")).thenReturn(true);

    assertThat(check.lookup("CJ_LOGISTICS", "1234-5678")).isEqualTo(TrackingLookup.FOUND);
  }

  @Test
  void waybillTheCarrierDoesNotKnowIsNotFound() {
    when(carriers.exists(CarrierCode.HANJIN, "0012")).thenReturn(false);

    assertThat(check.lookup("HANJIN", "0012")).isEqualTo(TrackingLookup.NOT_FOUND);
  }

  @Test
  void malformedWaybillIsNotFoundWithoutAVendorCall() {
    assertThat(check.lookup("CJ_LOGISTICS", "a b")).isEqualTo(TrackingLookup.NOT_FOUND);
    org.mockito.Mockito.verifyNoInteractions(carriers);
  }

  @Test
  void failedLookupIsUnavailable() {
    when(carriers.exists(CarrierCode.LOTTE, "9999"))
        .thenThrow(new CarrierUnavailableException("down", null));

    assertThat(check.lookup("LOTTE", "9999")).isEqualTo(TrackingLookup.UNAVAILABLE);
  }

  @Test
  void lookupNeedsAStoredCarrierCode() {
    assertThatThrownBy(() -> check.lookup("FEDEX", "1234"))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
