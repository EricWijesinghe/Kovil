package com.kovil.catalog.api;

import java.util.UUID;

/**
 * A variant as the catalog sees it now. {@code purchasable} is true only while the product is LIVE.
 */
public record SkuSnapshot(
    long skuId,
    UUID skuPublicId,
    UUID productPublicId,
    long sellerUserId,
    String productTitle,
    String size,
    String color,
    long priceKrw,
    boolean purchasable) {}
