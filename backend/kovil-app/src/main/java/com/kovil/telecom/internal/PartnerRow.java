package com.kovil.telecom.internal;

import java.util.UUID;

record PartnerRow(
    UUID id,
    String code,
    String name,
    boolean enabled,
    String handoffUrl,
    byte[] webhookSecretEnc) {}
