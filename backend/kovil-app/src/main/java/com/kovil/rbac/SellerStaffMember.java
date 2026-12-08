package com.kovil.rbac;

import java.util.UUID;

/** One staff row as the seller's owner sees it; the phone is already masked. */
public record SellerStaffMember(
    UUID publicId, SellerStaffRole role, String displayName, String phoneMasked) {}
