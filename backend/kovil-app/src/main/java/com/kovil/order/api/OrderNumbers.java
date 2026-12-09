package com.kovil.order.api;

import java.util.Optional;
import java.util.UUID;

/**
 * Port for other modules that show the human-facing order number (e.g. "KV-20261208-0001") instead
 * of the id.
 */
public interface OrderNumbers {

  Optional<String> orderNoOf(UUID orderId);
}
