package com.kovil.system;

import com.kovil.system.api.FlagSubject;
import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;

/**
 * Pure decision: kill switch, enabled, role/locale targeting, then deterministic rollout bucket.
 */
final class FlagEvaluator {

  private static final int BUCKETS = 100;

  private FlagEvaluator() {}

  static boolean evaluate(FeatureFlag flag, FlagSubject subject) {
    if (flag.killSwitch() || !flag.enabled()) {
      return false;
    }
    if (!flag.targetRoles().isEmpty()
        && subject.roles().stream().noneMatch(flag.targetRoles()::contains)) {
      return false;
    }
    if (!flag.targetLocales().isEmpty() && !flag.targetLocales().contains(subject.locale())) {
      return false;
    }
    return bucket(flag.key(), subject.targetingKey()) < flag.rolloutPct();
  }

  /**
   * Stable 0-99 bucket per (flag, subject), so a user keeps the same answer while rollout grows.
   */
  static int bucket(String key, String targetingKey) {
    CRC32 crc = new CRC32();
    crc.update(
        (key + ':' + (targetingKey == null ? "" : targetingKey)).getBytes(StandardCharsets.UTF_8));
    return (int) (crc.getValue() % BUCKETS);
  }
}
