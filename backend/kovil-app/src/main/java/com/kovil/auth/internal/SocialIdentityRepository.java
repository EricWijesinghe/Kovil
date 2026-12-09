package com.kovil.auth.internal;

import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Provider subject (OIDC sub) to Kovil user id, shared by Kakao, Google and Apple. */
@Repository
class SocialIdentityRepository {

  private final JdbcClient jdbc;

  SocialIdentityRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  Optional<Long> userId(String provider, String subject) {
    return jdbc.sql("SELECT user_id FROM user_social_identity WHERE provider = :p AND subject = :s")
        .param("p", provider)
        .param("s", subject)
        .query(Long.class)
        .optional();
  }

  void link(String provider, String subject, long userId) {
    jdbc.sql("INSERT INTO user_social_identity (provider, subject, user_id) VALUES (:p, :s, :u)")
        .param("p", provider)
        .param("s", subject)
        .param("u", userId)
        .update();
  }
}
