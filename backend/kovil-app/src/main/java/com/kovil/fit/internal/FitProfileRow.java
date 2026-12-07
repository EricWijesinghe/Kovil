package com.kovil.fit.internal;

/** Stored fit profile row: metrics are sealed envelopes, null unless the user opted in. */
record FitProfileRow(
    long userId, boolean bodyOptIn, byte[] heightEnc, byte[] weightEnc, String bodyShape) {}
