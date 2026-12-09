package com.kovil.cart.api;

import com.kovil.cart.api.CartDtos.CartItemUpdate;
import com.kovil.cart.api.CartDtos.CartMerge;
import com.kovil.cart.api.CartDtos.CartView;
import com.kovil.cart.internal.CartService;
import com.kovil.shared.security.Actor;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Customer cart. Every call acts on the caller's own cart only. */
@RestController
@RequestMapping("/v1/cart")
public class CartController {

  private static final String WRITE = "hasAuthority('" + CartPermissions.CART_WRITE + "')";

  private final CartService service;

  public CartController(CartService service) {
    this.service = service;
  }

  @GetMapping
  @PreAuthorize(WRITE)
  public CartView get(Authentication authentication) {
    return service.get(Actor.from(authentication).userId());
  }

  /**
   * Sign-in merge of the guest cart. Idempotent: replaying the same lines leaves the cart
   * unchanged.
   */
  @PostMapping("/merge")
  @PreAuthorize(WRITE)
  public CartView merge(Authentication authentication, @RequestBody CartMerge merge) {
    return service.merge(Actor.from(authentication).userId(), merge.items());
  }

  @PutMapping("/items/{skuId}")
  @PreAuthorize(WRITE)
  public CartView setQty(
      Authentication authentication, @PathVariable UUID skuId, @RequestBody CartItemUpdate update) {
    return service.setQty(Actor.from(authentication).userId(), skuId, update.qty());
  }

  @DeleteMapping("/items/{skuId}")
  @PreAuthorize(WRITE)
  public CartView remove(Authentication authentication, @PathVariable UUID skuId) {
    return service.remove(Actor.from(authentication).userId(), skuId);
  }
}
