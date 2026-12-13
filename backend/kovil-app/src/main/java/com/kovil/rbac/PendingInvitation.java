package com.kovil.rbac;

import java.util.UUID;

/** A seller's invitation waiting for the invitee to accept or decline. */
public record PendingInvitation(UUID publicId, String shopName, SellerStaffRole role) {}
