package com.kovil.user.api;

import com.kovil.shared.security.Role;
import java.util.Set;
import java.util.UUID;

/** Account snapshot. {@code id} is the internal BIGINT key; never expose it over the API. */
public record UserAccount(
    long id,
    UUID publicId,
    String displayName,
    String locale,
    UserStatus status,
    Set<Role> roles) {}
