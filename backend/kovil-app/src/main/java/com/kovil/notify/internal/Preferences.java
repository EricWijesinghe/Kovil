package com.kovil.notify.internal;

/** Channel toggles for both categories. Defaults are applied by the schema. */
record Preferences(Toggles service, Toggles marketing) {

  record Toggles(boolean push, boolean sms, boolean email) {}
}
