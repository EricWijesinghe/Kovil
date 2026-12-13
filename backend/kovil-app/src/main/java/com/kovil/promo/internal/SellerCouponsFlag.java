package com.kovil.promo.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.system.api.FeatureFlags;
import com.kovil.system.api.FlagSubject;
import java.util.function.BooleanSupplier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Seller-funded coupons are phase 2 (service plan 3.5.3, improvement report 5장); MVP coupons are
 * issued by Kovil only. Flag {@code promo.seller_coupons} is off unless the developer console turns
 * it on (unknown flags fail closed), so seller coupon creation, claiming, follow issuance, store
 * listing and checkout use stay closed in MVP.
 */
@Component
class SellerCouponsFlag {

  static final String KEY = "promo.seller_coupons";

  private final BooleanSupplier enabled;

  @Autowired
  SellerCouponsFlag(FeatureFlags flags) {
    this(() -> flags.isEnabled(KEY, FlagSubject.anonymous(null)));
  }

  SellerCouponsFlag(BooleanSupplier enabled) {
    this.enabled = enabled;
  }

  boolean enabled() {
    return enabled.getAsBoolean();
  }

  /** 404 while seller coupons are a phase-2 feature, so clients treat the route as absent. */
  void requireEnabled() {
    if (!enabled()) {
      throw new ApiException(
          HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Seller coupons are not available yet");
    }
  }
}
