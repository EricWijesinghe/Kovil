package com.kovil.shared.db;

import com.zaxxer.hikari.HikariDataSource;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.datasource.LazyConnectionDataSourceProxy;

/**
 * Active only when kovil.db.replica.enabled=true. Replaces the auto-configured DataSource with a
 * writer/reader pair behind one routing DataSource. The reader uses the same credentials as the
 * writer (RDS replicas share the primary's users). The lazy proxy defers connection acquisition
 * until the first statement, after the transaction's read-only flag is known.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "kovil.db.replica.enabled", havingValue = "true")
class ReadReplicaConfig {

  @Bean(name = "writerDataSource")
  DataSource writerDataSource(DataSourceProperties properties) {
    return properties.initializeDataSourceBuilder().type(HikariDataSource.class).build();
  }

  @Bean(name = "readerDataSource")
  DataSource readerDataSource(
      DataSourceProperties properties, @Value("${kovil.db.replica.url:}") String replicaUrl) {
    if (replicaUrl == null || replicaUrl.isBlank()) {
      throw new IllegalStateException(
          "kovil.db.replica.url is required when the replica is enabled");
    }
    return properties
        .initializeDataSourceBuilder()
        .type(HikariDataSource.class)
        .url(replicaUrl)
        .build();
  }

  @Bean
  @Primary
  DataSource dataSource(
      @Qualifier("writerDataSource") DataSource writerDataSource,
      @Qualifier("readerDataSource") DataSource readerDataSource) {
    return new LazyConnectionDataSourceProxy(
        new ReadWriteRoutingDataSource(writerDataSource, readerDataSource));
  }
}
