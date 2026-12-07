package com.kovil.system.ops;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Semver floor check for app.min_version. An unparseable client version counts as below the floor.
 */
public final class VersionGate {

  /** OK = at or above floor. SOFT_UPDATE = prompt, dismissible. HARD_UPDATE = blocked. */
  public enum Verdict {
    OK,
    SOFT_UPDATE,
    HARD_UPDATE
  }

  private static final Pattern SEMVER = Pattern.compile("^(\\d{1,6})\\.(\\d{1,6})\\.(\\d{1,6})$");

  private VersionGate() {}

  public static boolean isSemver(String version) {
    return version != null && SEMVER.matcher(version).matches();
  }

  /**
   * Returns the verdict for a client version against a floor. A null client version is not gated.
   */
  public static Verdict verdict(String clientVersion, String floor, boolean hard) {
    if (clientVersion == null) {
      return Verdict.OK;
    }
    boolean below = !isSemver(clientVersion) || compare(clientVersion, floor) < 0;
    if (!below) {
      return Verdict.OK;
    }
    return hard ? Verdict.HARD_UPDATE : Verdict.SOFT_UPDATE;
  }

  /** Both arguments must be valid semver. Returns negative, zero or positive. */
  static int compare(String a, String b) {
    int[] x = parts(a);
    int[] y = parts(b);
    for (int i = 0; i < x.length; i++) {
      int c = Integer.compare(x[i], y[i]);
      if (c != 0) {
        return c;
      }
    }
    return 0;
  }

  private static int[] parts(String version) {
    Matcher m = SEMVER.matcher(version);
    if (!m.matches()) {
      throw new IllegalArgumentException("not semver: " + version);
    }
    return new int[] {
      Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3))
    };
  }
}
