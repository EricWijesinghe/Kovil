package com.kovil.system.live;

/** One SSE message: which key changed and the epoch version it produced. */
public record LiveEvent(String key, long version) {}
