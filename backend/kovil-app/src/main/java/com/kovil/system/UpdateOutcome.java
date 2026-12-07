package com.kovil.system;

/** Result of a settings write: 200 with the setting, or 202 with the pending change request. */
public sealed interface UpdateOutcome {

  record Applied(Setting setting) implements UpdateOutcome {}

  record Requested(ChangeRequest request) implements UpdateOutcome {}
}
