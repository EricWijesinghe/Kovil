package com.kovil.shared.db;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class ReadWriteRoutingDataSourceTest {

  private static final long WINDOW = ReadWriteRoutingDataSource.READ_YOUR_WRITES_WINDOW.toNanos();

  @Test
  void readOnlyTransactionWithoutRecentWriteGoesToReader() {
    assertThat(ReadWriteRoutingDataSource.route(true, true, Long.MAX_VALUE))
        .isEqualTo(ReadWriteRoutingDataSource.READER);
  }

  @Test
  void readOnlyTransactionAfterRecentWriteStaysOnWriter() {
    assertThat(ReadWriteRoutingDataSource.route(true, true, WINDOW - 1))
        .isEqualTo(ReadWriteRoutingDataSource.WRITER);
  }

  @Test
  void readOnlyTransactionJustOutsideWindowGoesToReader() {
    assertThat(ReadWriteRoutingDataSource.route(true, true, WINDOW + 1))
        .isEqualTo(ReadWriteRoutingDataSource.READER);
  }

  @Test
  void writeTransactionAlwaysGoesToWriter() {
    assertThat(ReadWriteRoutingDataSource.route(true, false, Long.MAX_VALUE))
        .isEqualTo(ReadWriteRoutingDataSource.WRITER);
  }

  @Test
  void nonTransactionalWorkGoesToWriter() {
    assertThat(ReadWriteRoutingDataSource.route(false, true, Long.MAX_VALUE))
        .isEqualTo(ReadWriteRoutingDataSource.WRITER);
  }

  @Test
  void windowIsTwoSeconds() {
    assertThat(ReadWriteRoutingDataSource.READ_YOUR_WRITES_WINDOW).isEqualTo(Duration.ofSeconds(2));
  }
}
