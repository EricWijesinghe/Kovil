package com.kovil.user.api;

import java.util.UUID;

/** Published on every status change. Auth listens and revokes sessions for LOCKED and DELETED. */
public record UserStatusChanged(long userId, UUID publicId, UserStatus status) {}
