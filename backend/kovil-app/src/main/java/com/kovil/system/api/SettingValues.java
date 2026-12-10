package com.kovil.system.api;

/** Read-only access to effective setting values for other modules. */
public interface SettingValues {

  long resolveLong(String key);
}
