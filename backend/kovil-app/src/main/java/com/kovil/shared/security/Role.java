package com.kovil.shared.security;

/** Role hierarchy, highest first. A role is a grant on an account, not a separate account type. */
public enum Role {
  DEVELOPER,
  ADMIN,
  STAFF,
  SELLER,
  CUSTOMER
}
