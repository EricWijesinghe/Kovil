package com.kovil.bundle.api;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Port for the newcomer hub and checkout. Implemented in bundle.internal. */
public interface BundleApi {

  /** LIVE bundles for one need, with derived stock. Empty for an unknown need. */
  List<BundleDtos.BundleSummary> liveByNeed(String needSlug);

  /**
   * Component SKU quantities for buying {@code bundleQty} kits. Feed the result to {@code
   * InventoryApi.hold} so the kit reserves every component atomically. Throws NOT_FOUND unless the
   * bundle is LIVE.
   */
  Map<Long, Integer> skuQuantities(UUID bundlePublicId, int bundleQty);
}
