package com.kovil.catalog.api;

import java.util.UUID;

/**
 * Published in the same transaction as the LIVE transition. Consumers: search index, web ISR purge.
 */
public record ProductApproved(UUID productId, long sellerUserId) {}
