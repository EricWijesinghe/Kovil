package com.kovil.catalog.api;

import java.util.UUID;

/** Published in the takedown transaction; notify sends the seller a notice from it. */
public record ProductTakenDown(
    UUID productId, long sellerUserId, String title, TakedownReason reason) {}
