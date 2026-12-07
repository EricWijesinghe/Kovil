package com.kovil.supportassist.internal;

import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Human hand-off tickets opened when the assistant is unsure. */
@Repository
class TicketRepository {

  private final JdbcClient jdbc;

  TicketRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  void insert(UUID id, long userId, String redactedSummary) {
    jdbc.sql(
            """
            INSERT INTO support_ticket (id, user_id, summary) VALUES (:id, :user, :summary)
            """)
        .param("id", id)
        .param("user", userId)
        .param("summary", redactedSummary)
        .update();
  }
}
