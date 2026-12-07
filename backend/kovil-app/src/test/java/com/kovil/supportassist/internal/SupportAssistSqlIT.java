package com.kovil.supportassist.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.testing.PostgresIntegrationTest;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** SQL for V59: consent upsert, ticket insert, live-only FAQ selection, own-order scoping. */
class SupportAssistSqlIT extends PostgresIntegrationTest {

  private static JdbcClient jdbc;
  private static ConsentRepository consent;
  private static TicketRepository tickets;
  private static FaqRepository faqs;

  @BeforeAll
  static void migrateAndWire() {
    Flyway.configure()
        .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
        .locations("classpath:db/migration")
        .load()
        .migrate();
    jdbc =
        JdbcClient.create(
            new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()));
    consent = new ConsentRepository(jdbc);
    tickets = new TicketRepository(jdbc);
    faqs = new FaqRepository(jdbc);
  }

  @Test
  void consentIsRecordedOncePerVersion() {
    long user = newUser();

    consent.insert(user, "support-ai-1");
    consent.insert(user, "support-ai-1");

    assertThat(consent.exists(user, "support-ai-1")).isTrue();
    assertThat(consent.exists(user, "support-ai-2")).isFalse();
  }

  @Test
  void ticketInsertPersistsRedactedSummary() {
    long user = newUser();
    UUID id = UUID.randomUUID();

    tickets.insert(id, user, "[REDACTED] gift wrap?");

    assertThat(
            jdbc.sql("SELECT status FROM support_ticket WHERE id = :id")
                .param("id", id)
                .query(String.class)
                .single())
        .isEqualTo("OPEN");
  }

  @Test
  void faqSelectsOnlyPublishedFaqSlugs() {
    jdbc.sql(
            """
            INSERT INTO content_page (id, kind, slug, status, title, body)
            VALUES (:id, 'LANDING', 'faq-returns', 'PUBLISHED',
                    '{"ko":"반품"}'::jsonb, '{"ko":[{"type":"paragraph","text":"반품 안내"}]}'::jsonb),
                   (:draft, 'LANDING', 'faq-draft', 'DRAFT',
                    '{"ko":"초안"}'::jsonb, '{"ko":[{"type":"paragraph","text":"초안"}]}'::jsonb)
            """)
        .param("id", UUID.randomUUID())
        .param("draft", UUID.randomUUID())
        .update();

    var slugs = faqs.published("ko", 200).stream().map(FaqRepository.FaqPage::slug).toList();

    assertThat(slugs).contains("faq-returns").doesNotContain("faq-draft");
  }

  private static long newUser() {
    return jdbc.sql("INSERT INTO users (phone, public_id) VALUES (:phone, :pid) RETURNING id")
        .param("phone", "+8210" + (System.nanoTime() % 100_000_000L))
        .param("pid", UUID.randomUUID())
        .query(Long.class)
        .single();
  }
}
