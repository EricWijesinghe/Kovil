package com.kovil.promo.api;

import static com.kovil.promo.api.PromoPermissions.PROMO_USE;

import com.kovil.promo.api.PromoDtos.ClaimRequest;
import com.kovil.promo.api.PromoDtos.StoreCoupon;
import com.kovil.promo.api.PromoDtos.WalletCoupon;
import com.kovil.promo.internal.PromoService;
import com.kovil.shared.security.Actor;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Buyer coupon wallet: list owned coupons and claim a code into the wallet. */
@RestController
@RequestMapping("/v1/me/coupons")
public class PromoController {

  private static final String USE = "hasAuthority('" + PROMO_USE + "')";

  private final PromoService promo;

  public PromoController(PromoService promo) {
    this.promo = promo;
  }

  @GetMapping
  @PreAuthorize(USE)
  public List<WalletCoupon> wallet(Authentication authentication) {
    return promo.wallet(Actor.from(authentication).userId());
  }

  @PostMapping("/claim")
  @PreAuthorize(USE)
  public WalletCoupon claim(Authentication authentication, @RequestBody ClaimRequest request) {
    return promo.claim(Actor.from(authentication).userId(), request.code());
  }

  /** Claims a CLAIM-mode seller coupon shown on the store page. */
  @PostMapping("/{couponId}/claim")
  @PreAuthorize(USE)
  public WalletCoupon claimById(Authentication authentication, @PathVariable UUID couponId) {
    return promo.claimById(Actor.from(authentication).userId(), couponId);
  }

  /** Coupons a buyer can claim or receive from a seller, for the store page. */
  @GetMapping("/stores/{sellerUserId}")
  @PreAuthorize(USE)
  public List<StoreCoupon> storeCoupons(@PathVariable long sellerUserId) {
    return promo.storeCoupons(sellerUserId);
  }
}
