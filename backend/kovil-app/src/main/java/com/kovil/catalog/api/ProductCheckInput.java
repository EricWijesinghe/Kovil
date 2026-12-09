package com.kovil.catalog.api;

/**
 * What a validation rule sees about a registration. Label rules read the stored attributes of
 * {@code productId} against the schema of {@code categoryId}.
 */
public record ProductCheckInput(
    String title, String description, String brand, long productId, long categoryId) {}
