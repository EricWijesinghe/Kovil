package com.kovil.shared.events;

import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** {@code processed_message}: the consumer dedupe ledger. */
@Repository
class ProcessedMessageRepository {

  private final JdbcClient jdbc;

  ProcessedMessageRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** True when this call claimed the message; false when it was already processed. */
  boolean markIfNew(String consumer, UUID messageId) {
    return jdbc.sql(
                """
            INSERT INTO processed_message (consumer, message_id) VALUES (:consumer, :messageId)
            ON CONFLICT DO NOTHING
            """)
            .param("consumer", consumer)
            .param("messageId", messageId)
            .update()
        == 1;
  }
}
