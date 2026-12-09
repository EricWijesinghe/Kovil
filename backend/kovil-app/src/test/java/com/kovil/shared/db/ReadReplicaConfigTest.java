package com.kovil.shared.db;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.jdbc.autoconfigure.DataSourceProperties;
import org.springframework.jdbc.datasource.LazyConnectionDataSourceProxy;
import org.springframework.transaction.support.TransactionSynchronizationManager;

class ReadReplicaConfigTest {

  private final ReadReplicaConfig config = new ReadReplicaConfig();

  @Test
  void blankReplicaUrlFallsBackToWriter() {
    DataSource writer = mock(DataSource.class);

    DataSource reader = config.readerDataSource(writer, new DataSourceProperties(), "  ");

    assertThat(reader).isSameAs(writer);
  }

  @Test
  void configuredReplicaUrlBuildsSeparateReader() {
    DataSource writer = mock(DataSource.class);
    DataSourceProperties properties = new DataSourceProperties();
    properties.setUrl("jdbc:postgresql://writer.invalid:5432/kovil");

    DataSource reader =
        config.readerDataSource(writer, properties, "jdbc:postgresql://replica.invalid:5432/kovil");

    assertThat(reader).isNotSameAs(writer);
  }

  @Test
  void readOnlyTransactionRoutesLookupKeyToReader() {
    DataSource writer = mock(DataSource.class);
    DataSource reader = mock(DataSource.class);
    var routing = new ReadWriteRoutingDataSource(writer, reader);
    TransactionSynchronizationManager.initSynchronization();
    try {
      TransactionSynchronizationManager.setActualTransactionActive(true);
      TransactionSynchronizationManager.setCurrentTransactionReadOnly(true);

      assertThat(routing.determineCurrentLookupKey()).isEqualTo(ReadWriteRoutingDataSource.READER);
    } finally {
      TransactionSynchronizationManager.clear();
    }
  }

  @Test
  void primaryDataSourceIsLazyProxyOverRouting() {
    DataSource writer = mock(DataSource.class);

    DataSource primary = config.dataSource(writer, mock(DataSource.class));

    assertThat(primary).isInstanceOf(LazyConnectionDataSourceProxy.class);
  }
}
