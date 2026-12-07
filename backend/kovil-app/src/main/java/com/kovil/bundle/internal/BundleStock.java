package com.kovil.bundle.internal;

import java.util.List;

/**
 * Kits sellable from component stock: the minimum over components of floor(available / qty). Any
 * component whose product is not LIVE makes the whole kit unsellable.
 */
final class BundleStock {

  private BundleStock() {}

  /**
   * One component line: qty per kit, sellable units of its SKU, and whether its product is LIVE.
   */
  record Component(int qty, int available, boolean live) {}

  static int units(List<Component> components) {
    if (components.isEmpty()) {
      return 0;
    }
    return components.stream().mapToInt(BundleStock::kits).min().orElse(0);
  }

  private static int kits(Component c) {
    if (!c.live()) {
      return 0;
    }
    return Math.max(0, c.available()) / c.qty();
  }
}
