package com.kovil.shipping.api;

import static com.kovil.order.api.OrderPermissions.SELLER_ORDER_READ;

import com.kovil.integration.carrier.api.CarrierCode;
import java.util.Arrays;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Supported carriers for waybill entry, in display order. Ship calls accept only these codes. */
@RestController
public class SellerCarrierController {

  private static final List<CarrierOption> OPTIONS =
      Arrays.stream(CarrierCode.values())
          .map(c -> new CarrierOption(c.wireCode(), c.labelKo(), c.labelEn()))
          .toList();

  @GetMapping("/v1/seller/carriers")
  @PreAuthorize("hasAuthority('" + SELLER_ORDER_READ + "')")
  public List<CarrierOption> list() {
    return OPTIONS;
  }
}
