package com.kovil.system.ops;

/**
 * A live check that must pass before its feature flag can be enabled (ADR-028). Implementations are
 * Spring beans; one per key. Examples: payments sandbox charge, SMS test send, search index probe.
 */
public interface FeatureSelfTest {

  /** The feature flag key this check gates. */
  String key();

  /** True only when the live check passed. */
  boolean run();
}
