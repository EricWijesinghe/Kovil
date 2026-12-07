package com.kovil.fraud.internal;

/**
 * Port for brief text. Bedrock adapter (Converse API) gated by config; the rules adapter is the
 * default.
 */
interface BriefModel {

  /** Source label stored with the brief: RULES or BEDROCK. */
  String source();

  /** Receives the redacted prompt; implementations must not add personal data. */
  String summarize(KpiSnapshot snapshot, String redactedPrompt);
}
