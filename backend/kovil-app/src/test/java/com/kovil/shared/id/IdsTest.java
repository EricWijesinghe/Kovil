package com.kovil.shared.id;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class IdsTest {

  private static final long MILLIS = 1_700_000_000_000L;

  @Test
  void generatedIdIsVersion7WithRfc4122Variant() {
    UUID id = Ids.newUuidV7();

    assertThat(id.version()).isEqualTo(7);
    assertThat(id.variant()).isEqualTo(2);
  }

  @Test
  void timestampIsEmbeddedInHighBits() {
    UUID id = Ids.uuidV7(MILLIS, 0L, 0L);

    assertThat(id.getMostSignificantBits() >>> 16).isEqualTo(MILLIS);
  }

  @Test
  void laterTimestampSortsAfterEarlierAsString() {
    String earlier = Ids.uuidV7(MILLIS, 0xFFFL, -1L).toString();
    String later = Ids.uuidV7(MILLIS + 1, 0L, 0L).toString();

    assertThat(earlier).isLessThan(later);
  }

  @Test
  void generatedIdIsCloseToNow() {
    long before = Instant.now().toEpochMilli();
    long embedded = Ids.newUuidV7().getMostSignificantBits() >>> 16;

    assertThat(embedded).isBetween(before - 1_000, before + 1_000);
  }
}
