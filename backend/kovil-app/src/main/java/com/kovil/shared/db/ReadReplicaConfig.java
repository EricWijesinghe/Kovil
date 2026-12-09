package com.kovil.shared.db;

import com.zaxxer.hikari.HikariDataSource;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.jdbc.autoconfigure.DataSourceProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.datasource.LazyConnectionDataSourceProxy;

/**
 * Active only when kovil.db.replica.enabled=true. Replaces the auto-configured DataSource with a
 * writer/reader pair behind one routing DataSource. The reader uses the same credentials as the
 * writer (RDS replicas share the primary's users). A blank kovil.db.replica.url falls back to the
 * writer for reads, so an environment without a replica endpoint still boots. The lazy proxy defers
 * connection acquisition until the first statement, after the transaction's read-only flag is
 * known.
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
      @Qualifier("writerDataSource") DataSource writerDataSource,
      DataSourceProperties properties,
      @Value("${kovil.db.replica.url:}") String replicaUrl) {
    if (replicaUrl == null || replicaUrl.isBlank()) {
      return writerDataSource;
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
