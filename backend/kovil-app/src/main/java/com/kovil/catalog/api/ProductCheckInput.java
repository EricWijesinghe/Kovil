package com.kovil.catalog.api;

/** What a validation rule sees about a registration. Add fields here as rules need them. */
public record ProductCheckInput(String title, String description, String brand) {}
