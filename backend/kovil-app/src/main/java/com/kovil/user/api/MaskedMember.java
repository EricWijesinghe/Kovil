package com.kovil.user.api;

import java.time.Instant;
import java.util.UUID;

/** Member search row for the console. Name, email and phone are masked; a reveal is audited. */
public record MaskedMember(
    UUID id,
    String name,
    String emailMasked,
    String phoneMasked,
    String status,
    Instant joinedAt) {}
