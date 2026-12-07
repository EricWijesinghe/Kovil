package com.kovil.user.internal;

import java.util.UUID;

public record UserRow(long id, UUID publicId, String displayName, String locale, String status) {}
