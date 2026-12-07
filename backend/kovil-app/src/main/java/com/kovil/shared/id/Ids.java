package com.kovil.shared.id;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.UUID;

/** RFC 9562 UUIDv7 generator: 48-bit Unix millis, then random bits. Sorts by creation time. */
public final class Ids {

  private static final SecureRandom RANDOM = new SecureRandom();
  private static final int TIMESTAMP_SHIFT = 16;
  private static final long TIMESTAMP_MASK = 0xFFFF_FFFF_FFFFL;
  private static final long VERSION_7 = 0x7000L;
  private static final long RAND_A_MASK = 0x0FFFL;
  private static final long VARIANT_RFC4122 = 0x8000_0000_0000_0000L;
  private static final long RAND_B_MASK = 0x3FFF_FFFF_FFFF_FFFFL;

  private Ids() {}

  public static UUID newUuidV7() {
    return uuidV7(Instant.now().toEpochMilli(), RANDOM.nextLong(), RANDOM.nextLong());
  }

  static UUID uuidV7(long unixMillis, long randA, long randB) {
    long msb =
        ((unixMillis & TIMESTAMP_MASK) << TIMESTAMP_SHIFT) | VERSION_7 | (randA & RAND_A_MASK);
    long lsb = VARIANT_RFC4122 | (randB & RAND_B_MASK);
    return new UUID(msb, lsb);
  }
}
