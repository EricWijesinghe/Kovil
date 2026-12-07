package com.kovil.catalog.api;

import java.util.UUID;

/** Published in the same transaction as a seller price edit. Consumers: price-protection. */
public record ProductPriceChanged(UUID productId, long oldPriceKrw, long newPriceKrw) {}
