package com.kovil.telecom.internal;

import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** SQL for partners. The webhook secret is stored encrypted (FieldCipher envelope). */
@Repository
class PartnerRepository {

  private static final String SELECT =
      """
      SELECT id, code, name, enabled, handoff_url, webhook_secret_enc
        FROM telecom_partner
      """;

  private final JdbcClient jdbc;

  PartnerRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  Optional<PartnerRow> findByCode(String code) {
    return jdbc.sql(SELECT + " WHERE code = :code")
        .param("code", code)
        .query(PartnerRow.class)
        .optional();
  }

  Optional<PartnerRow> findById(UUID id) {
    return jdbc.sql(SELECT + " WHERE id = :id").param("id", id).query(PartnerRow.class).optional();
  }

  /** Null arguments keep the stored value. */
  void update(UUID id, Boolean enabled, String handoffUrl, byte[] secretEnc) {
    jdbc.sql(
            """
            UPDATE telecom_partner
               SET enabled = COALESCE(CAST(:enabled AS BOOLEAN), enabled),
                   handoff_url = COALESCE(CAST(:url AS TEXT), handoff_url),
                   webhook_secret_enc = COALESCE(CAST(:secret AS BYTEA), webhook_secret_enc),
                   updated_at = now()
             WHERE id = :id
            """)
        .param("enabled", enabled)
        .param("url", handoffUrl)
        .param("secret", secretEnc)
        .param("id", id)
        .update();
  }
}
