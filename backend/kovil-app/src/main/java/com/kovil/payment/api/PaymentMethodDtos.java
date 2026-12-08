package com.kovil.payment.api;

import jakarta.validation.constraints.NotBlank;
import java.util.List;

/** Checkout method list: enabled methods in display order, with the buyer's preselection. */
public final class PaymentMethodDtos {

  private PaymentMethodDtos() {}

  /**
   * pgFeeBp is the PG pass-through fee in basis points from the method's fee policy; null when
   * unset.
   */
  public record MethodOption(String method, Integer pgFeeBp) {}

  /**
   * lastUsed is the buyer's saved method; preselected is lastUsed when still enabled, else the
   * first enabled one.
   */
  public record MethodList(List<MethodOption> methods, String lastUsed, String preselected) {}

  public record LastUsedRequest(@NotBlank String method) {}
}
