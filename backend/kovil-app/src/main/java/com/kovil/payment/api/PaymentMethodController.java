package com.kovil.payment.api;

import com.kovil.payment.api.PaymentMethodDtos.LastUsedRequest;
import com.kovil.payment.api.PaymentMethodDtos.MethodList;
import com.kovil.payment.internal.PaymentMethodService;
import com.kovil.shared.security.Actor;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Buyer checkout method list and last-used memory. */
@RestController
@RequestMapping("/v1/payments/methods")
public class PaymentMethodController {

  private final PaymentMethodService methods;

  PaymentMethodController(PaymentMethodService methods) {
    this.methods = methods;
  }

  @GetMapping
  @PreAuthorize("hasAuthority('" + PaymentPermissions.CONFIRM + "')")
  public MethodList list(Authentication authentication) {
    return methods.listFor(Actor.from(authentication).userId());
  }

  @PutMapping("/last-used")
  @PreAuthorize("hasAuthority('" + PaymentPermissions.CONFIRM + "')")
  public void rememberLastUsed(
      Authentication authentication, @Valid @RequestBody LastUsedRequest body) {
    methods.rememberLastUsed(Actor.from(authentication).userId(), body.method());
  }
}
