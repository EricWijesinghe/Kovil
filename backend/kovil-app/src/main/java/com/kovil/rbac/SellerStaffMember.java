package com.kovil.rbac;

import java.util.UUID;

/**
 * One staff row as the seller's owner sees it; the phone is already masked. accepted is false while
 * the invitation is still pending (no permissions yet).
 */
public record SellerStaffMember(
    UUID publicId,
    SellerStaffRole role,
    String displayName,
    String phoneMasked,
    boolean accepted) {}
