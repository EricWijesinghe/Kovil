package com.kovil.telecom.internal;

import java.util.UUID;

/** Parsed after the signature check; the raw bytes are what was signed. */
record CallbackBody(String eventId, UUID orderId, String status) {}
