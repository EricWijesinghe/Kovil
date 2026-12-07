package com.kovil.ads;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;

/** Sticky A/B assignment: the same anonymous id and experiment always land in the same arm. */
public final class AbAssigner {

  private AbAssigner() {}

  /** Returns one of {@code variants}, chosen by SHA-256 of (experiment, anonId). */
  public static String assign(String experimentKey, String anonId, List<String> variants) {
    if (variants.isEmpty()) {
      throw new IllegalArgumentException("at least one variant is required");
    }
    long bucket = bucket(experimentKey + ":" + anonId);
    return variants.get((int) Math.floorMod(bucket, (long) variants.size()));
  }

  static long bucket(String input) {
    try {
      byte[] digest =
          MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.UTF_8));
      return ByteBuffer.wrap(digest).getLong() & Long.MAX_VALUE;
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 is required by the JVM spec", e);
    }
  }
}
