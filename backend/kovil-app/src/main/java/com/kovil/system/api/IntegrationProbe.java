package com.kovil.system.api;

/**
 * One provider's Test-connection check. Implementations make a single harmless call, never throw,
 * and return fixed messages (no provider bodies, no key material).
 */
public interface IntegrationProbe {

  /** Vendor id: toss, solapi, juso or maps. */
  String vendor();

  /** True when the adapter would run: enabled, and credentials from the control center or env. */
  boolean configured();

  ProbeResult probe();

  record ProbeResult(boolean ok, String message) {

    public static ProbeResult passed() {
      return new ProbeResult(true, "reachable and accepted");
    }

    public static ProbeResult notConfigured() {
      return new ProbeResult(false, "not configured");
    }

    public static ProbeResult rejected() {
      return new ProbeResult(false, "credentials rejected");
    }

    public static ProbeResult unreachable() {
      return new ProbeResult(false, "provider unreachable");
    }
  }
}
