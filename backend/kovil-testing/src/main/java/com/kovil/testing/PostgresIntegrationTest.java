package com.kovil.testing;

import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Base class: one PostgreSQL 17 container shared by every test in the JVM. Needs a running Docker
 * daemon.
 */
public abstract class PostgresIntegrationTest {

  protected static final PostgreSQLContainer POSTGRES =
      new PostgreSQLContainer(
          DockerImageName.parse("pgvector/pgvector:pg17").asCompatibleSubstituteFor("postgres"));

  static {
    POSTGRES.start();
  }
}
