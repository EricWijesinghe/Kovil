package com.kovil.shared.idempotency;

/** The HTTP status and JSON body of a finished money POST, replayed for the same key and body. */
public record StoredResponse(int status, String bodyJson) {}
