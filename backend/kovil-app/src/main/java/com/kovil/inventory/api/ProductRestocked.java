package com.kovil.inventory.api;

import java.util.UUID;

/**
 * Published when stock comes back for a product (returned or released units). Consumers:
 * back-in-stock alerts.
 */
public record ProductRestocked(UUID productId) {}
