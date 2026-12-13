package com.kovil.seller.internal;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** JdbcClient access to seller_terms_consent. Parameterized only. */
@Repository
class SellerTermsRepository {

  private final JdbcClient jdbc;

  SellerTermsRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  boolean exists(long userId, String version) {
    return jdbc.sql(
            "SELECT EXISTS (SELECT 1 FROM seller_terms_consent"
                + " WHERE user_id = :uid AND terms_version = :v)")
        .param("uid", userId)
        .param("v", version)
        .query(Boolean.class)
        .single();
  }

  void insertIfAbsent(long userId, String version, boolean marketingOptIn) {
    jdbc.sql(
            "INSERT INTO seller_terms_consent (user_id, terms_version, marketing_opt_in)"
                + " VALUES (:uid, :v, :m) ON CONFLICT (user_id, terms_version) DO NOTHING")
        .param("uid", userId)
        .param("v", version)
        .param("m", marketingOptIn)
        .update();
  }
}
