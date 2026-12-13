package com.kovil.shipping.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.order.api.OrderDtos.ShipmentRequest;
import com.kovil.order.api.WaybillCheck;
import com.kovil.order.api.WaybillCheck.TrackingLookup;
import com.kovil.shared.ratelimit.RateLimitExceededException;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;

class SellerCarrierControllerTest {

  private final WaybillCheck waybills = mock(WaybillCheck.class);
  private final RateLimiter limiter = mock(RateLimiter.class);
  private final Authentication authentication = mock(Authentication.class);
  private final SellerCarrierController controller = new SellerCarrierController(waybills, limiter);

  @BeforeEach
  void setUp() {
    when(authentication.getName()).thenReturn("7");
    when(waybills.carrierCode(any()))
        .thenAnswer(i -> CarrierCode.parse(i.getArgument(0)).map(CarrierCode::name));
  }

  @Test
  void listsEverySupportedCarrierWithWireCodeAndBothLabels() {
    List<CarrierOption> options = controller.list();

    assertThat(options).hasSize(CarrierCode.values().length);
    assertThat(options.get(0))
        .isEqualTo(new CarrierOption("cj_logistics", "CJ대한통운", "CJ Logistics"));
    assertThat(options)
        .extracting(CarrierOption::code)
        .containsExactly(
            "cj_logistics", "hanjin", "lotte", "epost", "logen", "kdexp", "daesin", "ilyang");
  }

  @Test
  void everyListedCodeIsAcceptedByTheShipRules() {
    assertThat(controller.list())
        .allSatisfy(o -> assertThat(CarrierCode.parse(o.code())).isPresent());
  }

  @Test
  void checkReportsTheCarrierLookupForTheCanonicalCode() {
    when(waybills.lookup("CJ_LOGISTICS", "689312045521")).thenReturn(TrackingLookup.FOUND);

    var result = controller.check(authentication, new ShipmentRequest("cj", " 689312045521 "));

    assertThat(result).isEqualTo(new WaybillCheckResult("cj_logistics", "689312045521", "FOUND"));
    verify(limiter).consume("7", SellerCarrierController.CHECK);
  }

  @Test
  void checkPassesNotFoundThrough() {
    when(waybills.lookup("HANJIN", "00123456")).thenReturn(TrackingLookup.NOT_FOUND);

    assertThat(controller.check(authentication, new ShipmentRequest("hanjin", "00123456")).result())
        .isEqualTo("NOT_FOUND");
  }

  @Test
  void unsupportedCarrierOrBadFormatIsRefusedWithoutAVendorCall() {
    assertThatThrownBy(() -> controller.check(authentication, new ShipmentRequest("fedex", "1234")))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.CARRIER_UNSUPPORTED));
    assertThatThrownBy(() -> controller.check(authentication, new ShipmentRequest("cj", "12 34")))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.VALIDATION_FAILED));
    verify(waybills, never()).lookup(any(), any());
  }

  @Test
  void overBudgetSellerIsRateLimitedBeforeTheLookup() {
    doThrow(new RateLimitExceededException("seller.waybill-check", 30))
        .when(limiter)
        .consume("7", SellerCarrierController.CHECK);

    assertThatThrownBy(
            () -> controller.check(authentication, new ShipmentRequest("cj", "689312045521")))
        .isInstanceOf(RateLimitExceededException.class);
    verify(waybills, never()).lookup(any(), any());
  }
}
