package com.kovil.shipping.api;

import static com.kovil.order.api.OrderPermissions.SELLER_ORDER_READ;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.order.api.OrderDtos.ShipmentRequest;
import com.kovil.order.api.WaybillCheck;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.ratelimit.RateRule;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Supported carriers for waybill entry and a pre-save carrier lookup, so the invoice screen can
 * show "조회 성공" before the seller saves. Ship calls run the same lookup again.
 */
@RestController
public class SellerCarrierController {

  private static final String READ = "hasAuthority('" + SELLER_ORDER_READ + "')";

  /** Each check is a vendor call; a seller's budget keeps one account from starving the poller. */
  static final RateRule CHECK = new RateRule("seller.waybill-check", 60, Duration.ofMinutes(1));

  private static final List<CarrierOption> OPTIONS =
      Arrays.stream(CarrierCode.values())
          .map(c -> new CarrierOption(c.wireCode(), c.labelKo(), c.labelEn()))
          .toList();

  private final WaybillCheck waybills;
  private final RateLimiter limiter;

  public SellerCarrierController(WaybillCheck waybills, RateLimiter limiter) {
    this.waybills = waybills;
    this.limiter = limiter;
  }

  @GetMapping("/v1/seller/carriers")
  @PreAuthorize(READ)
  public List<CarrierOption> list() {
    return OPTIONS;
  }

  @PostMapping("/v1/seller/waybill-checks")
  @PreAuthorize(READ)
  public WaybillCheckResult check(
      Authentication authentication, @RequestBody ShipmentRequest request) {
    String carrier =
        waybills
            .carrierCode(request == null ? null : request.carrierCode())
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.UNPROCESSABLE_CONTENT,
                        ErrorCode.CARRIER_UNSUPPORTED,
                        "carrierCode is not a supported carrier"));
    String trackingNo = request.trackingNo() == null ? null : request.trackingNo().trim();
    if (!TrackingNumbers.isValid(trackingNo)) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          ErrorCode.VALIDATION_FAILED,
          "trackingNo must be 4-40 letters, digits or hyphens");
    }
    limiter.consume(String.valueOf(Actor.from(authentication).userId()), CHECK);
    return new WaybillCheckResult(
        carrier.toLowerCase(Locale.ROOT), trackingNo, waybills.lookup(carrier, trackingNo).name());
  }
}
