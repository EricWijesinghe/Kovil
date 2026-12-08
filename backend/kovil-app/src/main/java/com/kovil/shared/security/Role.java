package com.kovil.shared.security;

/** Role hierarchy, highest first. A role is a grant on an account, not a separate account type. */
public enum Role {
  DEVELOPER,
  ADMIN,
  /** Finance permission bundle (ADR-056). Sits under ADMIN so STAFF-level grants reach it. */
  FINANCE,
  STAFF,
  SELLER,
  CUSTOMER
}
