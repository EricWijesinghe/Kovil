package com.kovil.fraud.internal;

/** Port for brief text. AiBriefModel implements it with a rules fallback (ADR-037). */
interface BriefModel {

  /** Text plus the source label stored with it: BEDROCK or RULES. */
  record Brief(String text, String source) {}

  /** Receives the redacted prompt; implementations must not add personal data. */
  Brief summarize(KpiSnapshot snapshot, String redactedPrompt);
}
