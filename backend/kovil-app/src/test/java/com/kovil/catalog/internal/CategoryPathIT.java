package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.testing.PostgresIntegrationTest;
import java.sql.Types;
import java.util.List;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Needs Docker (CI). Ordered root-to-leaf path and ko/en name fallback on categories.names. */
class CategoryPathIT extends PostgresIntegrationTest {

  private static JdbcClient jdbc;
  private static CatalogQueryRepository repo;

  @BeforeAll
  static void migrate() {
    Flyway.configure()
        .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
        .locations("classpath:db/migration")
        .load()
        .migrate();
    DataSource ds =
        new DriverManagerDataSource(
            POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    jdbc = JdbcClient.create(ds);
    repo = new CatalogQueryRepository(jdbc);
  }

  @Test
  void pathIsOrderedRootFirstAndFallsBackPerName() {
    long root = insert(null, "{\"en\":\"Root\",\"ko\":\"루트\"}");
    long mid = insert(root, "{\"ko\":\"중간\"}");
    long leaf = insert(mid, "{\"en\":\"Leaf\"}");

    assertThat(repo.categoryPath(leaf, "ko")).containsExactly("루트", "중간", "Leaf");
    assertThat(repo.categoryPath(leaf, "en")).containsExactly("Root", "중간", "Leaf");
    assertThat(repo.categoryPath(leaf, "ja")).containsExactly("Root", "중간", "Leaf");
  }

  @Test
  void nameWithNoLocalesFallsBackToSlug() {
    long root = insert(null, "{\"en\":\"Root\"}");
    String slug = "it-slug-" + UUID.randomUUID();
    long bare = insertWithSlug(root, slug, "{}");

    List<String> path = repo.categoryPath(bare, "ko");

    assertThat(path).containsExactly("Root", slug);
  }

  private static long insert(Long parent, String names) {
    return insertWithSlug(parent, "it-" + UUID.randomUUID(), names);
  }

  private static long insertWithSlug(Long parent, String slug, String names) {
    return jdbc.sql(
            """
            INSERT INTO categories (parent_id, slug, names, sort)
            VALUES (:p, :slug, CAST(:names AS jsonb), 0) RETURNING id
            """)
        .param("p", parent, Types.BIGINT)
        .param("slug", slug)
        .param("names", names)
        .query(Long.class)
        .single();
  }
}
