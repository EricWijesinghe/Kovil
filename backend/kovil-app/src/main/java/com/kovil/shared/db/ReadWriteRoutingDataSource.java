package com.kovil.shared.db;

import java.time.Duration;
import java.util.Map;
import javax.sql.DataSource;
import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Sends read-only transactions to the replica and everything else to the writer. A thread that
 * wrote in the last {@link #READ_YOUR_WRITES_WINDOW} keeps reading from the writer, so a user does
 * not miss their own write. Non-transactional work always goes to the writer.
 */
class ReadWriteRoutingDataSource extends AbstractRoutingDataSource {

  static final String WRITER = "writer";
  static final String READER = "reader";
  static final Duration READ_YOUR_WRITES_WINDOW = Duration.ofSeconds(2);

  private static final ThreadLocal<Long> LAST_WRITE_NANOS = new ThreadLocal<>();

  ReadWriteRoutingDataSource(DataSource writer, DataSource reader) {
    setTargetDataSources(Map.of(WRITER, writer, READER, reader));
    setDefaultTargetDataSource(writer);
    afterPropertiesSet();
  }

  @Override
  protected Object determineCurrentLookupKey() {
    boolean txActive = TransactionSynchronizationManager.isActualTransactionActive();
    boolean readOnly = TransactionSynchronizationManager.isCurrentTransactionReadOnly();
    long now = System.nanoTime();
    Long last = LAST_WRITE_NANOS.get();
    long sinceLastWrite = last == null ? Long.MAX_VALUE : now - last;
    if (txActive && !readOnly) {
      LAST_WRITE_NANOS.set(now);
    }
    return route(txActive, readOnly, sinceLastWrite);
  }

  /** Pure routing rule, separated for unit tests. */
  static String route(boolean txActive, boolean readOnly, long sinceLastWriteNanos) {
    boolean recentWrite = sinceLastWriteNanos <= READ_YOUR_WRITES_WINDOW.toNanos();
    return txActive && readOnly && !recentWrite ? READER : WRITER;
  }
}
