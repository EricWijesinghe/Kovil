package com.kovil.catalog.api;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Port for cart and order: variant lookups and price snapshots. Implemented in catalog.internal.
 */
public interface CatalogSkuApi {

  Optional<SkuSnapshot> findByPublicId(UUID skuPublicId);

  List<SkuSnapshot> findByIds(Collection<Long> skuIds);

  /** True when any of the SKUs belongs to the beauty (cosmetics) category tree (IR 고-15). */
  boolean anyCosmetics(Collection<Long> skuIds);
}
