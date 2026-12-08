package com.kovil.rbac;

/** Published when a role row is removed (revoke or replace). Auth revokes the user's sessions. */
public record UserRoleRemoved(long userId) {}
