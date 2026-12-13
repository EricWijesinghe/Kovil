package com.kovil.order.api;

import java.util.Optional;

/**
 * Carrier rules for a waybill at entry. Implemented by the shipping module over the carrier
 * registry, so the order module never depends on the carrier integration.
 */
public interface WaybillCheck {

  /**
   * The stored code (carrier enum name) for what the seller typed: the code in any case, a label or
   * a known alias such as {@code cj}. Empty when it is not a supported carrier.
   */
  Optional<String> carrierCode(String raw);
}
