package com.kovil.seller.internal;

import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class SellerTermsRepository {

  /** The versions a seller last agreed to; empty when they have never agreed. */
  record Agreement(String termsVersion, String feeNoticeVersion) {}

  private final JdbcClient jdbc;

  SellerTermsRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  Optional<Agreement> find(long userId) {
    return jdbc.sql(
            "SELECT terms_version, fee_notice_version FROM seller_terms_agreement WHERE user_id = :u")
        .param("u", userId)
        .query((rs, n) -> new Agreement(rs.getString(1), rs.getString(2)))
        .optional();
  }

  void upsert(long userId, Agreement agreement) {
    jdbc.sql(
            """
            INSERT INTO seller_terms_agreement (user_id, terms_version, fee_notice_version)
            VALUES (:u, :t, :f)
            ON CONFLICT (user_id) DO UPDATE SET terms_version = EXCLUDED.terms_version,
              fee_notice_version = EXCLUDED.fee_notice_version, agreed_at = now()
            """)
        .param("u", userId)
        .param("t", agreement.termsVersion())
        .param("f", agreement.feeNoticeVersion())
        .update();
  }
}
