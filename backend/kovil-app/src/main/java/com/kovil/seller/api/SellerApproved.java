package com.kovil.seller.api;

import java.util.UUID;

/** Published in the same transaction as the approval; rbac listens and grants the SELLER role. */
public record SellerApproved(UUID sellerId, long userId) {}
