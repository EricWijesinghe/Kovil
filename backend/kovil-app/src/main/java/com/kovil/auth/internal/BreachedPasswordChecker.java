package com.kovil.auth.internal;

/**
 * Port: HIBP k-anonymity range check. Only the first five SHA-1 hex characters leave the server.
 */
interface BreachedPasswordChecker {

  boolean isBreached(String password);
}
