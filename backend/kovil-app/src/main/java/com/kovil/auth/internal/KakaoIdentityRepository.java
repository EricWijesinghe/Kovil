package com.kovil.auth.internal;

import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Provider subject to Kovil user id. */
@Repository
class KakaoIdentityRepository {

  private final JdbcClient jdbc;

  KakaoIdentityRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  Optional<Long> userId(String provider, String subject) {
    return jdbc.sql("SELECT user_id FROM user_social_identity WHERE provider = :p AND subject = :s")
        .param("p", provider)
        .param("s", subject)
        .query(Long.class)
        .optional();
  }

  boolean linked(long userId) {
    return jdbc.sql(
            "SELECT EXISTS (SELECT 1 FROM user_social_identity WHERE user_id = :u AND provider = 'KAKAO')")
        .param("u", userId)
        .query(Boolean.class)
        .single();
  }

  void link(String provider, String subject, long userId) {
    jdbc.sql("INSERT INTO user_social_identity (provider, subject, user_id) VALUES (:p, :s, :u)")
        .param("p", provider)
        .param("s", subject)
        .param("u", userId)
        .update();
  }
}
