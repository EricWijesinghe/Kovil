package com.kovil.system.ops;

import java.util.OptionalLong;

/**
 * Count of installs on a platform below a proposed floor. Client telemetry is not connected yet, so
 * the default returns empty and the console shows "not measured" instead of a made-up number.
 */
public interface InstallVersionSource {

  OptionalLong countBelow(String platform, String version);
}
