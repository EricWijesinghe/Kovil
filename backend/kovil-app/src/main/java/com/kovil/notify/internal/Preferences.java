package com.kovil.notify.internal;

/**
 * Channel toggles for both categories, plus the Chat and Community topic switches. Defaults are
 * applied by the schema.
 */
record Preferences(Toggles service, Toggles marketing, Topics topics) {

  Preferences(Toggles service, Toggles marketing) {
    this(service, marketing, new Topics(true, true));
  }

  record Toggles(boolean push, boolean sms, boolean email) {}

  record Topics(boolean chat, boolean community) {}
}
