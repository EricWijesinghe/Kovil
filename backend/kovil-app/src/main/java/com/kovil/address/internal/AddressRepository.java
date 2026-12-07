package com.kovil.address.internal;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** JdbcClient access to address. Every query is parameterized and filtered on user_id. */
@Repository
class AddressRepository {

  private static final String COLUMNS =
      "id, public_id, user_id, country_code, recipient_enc, phone_enc, road_ko_enc, road_en_enc,"
          + " detail_enc, postal_code, is_default";

  private final JdbcClient jdbc;

  AddressRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** Row lock on the owning user; serializes address-count checks and default switching. */
  void lockUser(long userId) {
    jdbc.sql("SELECT id FROM users WHERE id = :uid FOR UPDATE")
        .param("uid", userId)
        .query(Long.class)
        .optional();
  }

  List<AddressRow> findByUser(long userId) {
    return jdbc.sql(
            "SELECT " + COLUMNS + " FROM address WHERE user_id = :uid ORDER BY is_default DESC, id")
        .param("uid", userId)
        .query(AddressRow.class)
        .list();
  }

  Optional<AddressRow> findOwned(UUID publicId, long userId) {
    return jdbc.sql("SELECT " + COLUMNS + " FROM address WHERE public_id = :pid AND user_id = :uid")
        .param("pid", publicId)
        .param("uid", userId)
        .query(AddressRow.class)
        .optional();
  }

  long countByUser(long userId) {
    return jdbc.sql("SELECT count(*) FROM address WHERE user_id = :uid")
        .param("uid", userId)
        .query(Long.class)
        .single();
  }

  void clearDefault(long userId) {
    jdbc.sql("UPDATE address SET is_default = FALSE WHERE user_id = :uid AND is_default")
        .param("uid", userId)
        .update();
  }

  void insert(long userId, UUID publicId, AddressFields f) {
    jdbc.sql(
            """
            INSERT INTO address (public_id, user_id, country_code, recipient_enc, phone_enc,
              road_ko_enc, road_en_enc, detail_enc, postal_code, is_default)
            VALUES (:pid, :uid, :country, :recipient, :phone, :roadKo, :roadEn, :detail,
              :postal, :def)
            """)
        .param("pid", publicId)
        .param("uid", userId)
        .param("country", f.countryCode())
        .param("recipient", f.recipientEnc())
        .param("phone", f.phoneEnc())
        .param("roadKo", f.roadKoEnc())
        .param("roadEn", f.roadEnEnc())
        .param("detail", f.detailEnc())
        .param("postal", f.postalCode())
        .param("def", f.isDefault())
        .update();
  }

  int update(UUID publicId, long userId, AddressFields f) {
    return jdbc.sql(
            """
            UPDATE address SET country_code = :country, recipient_enc = :recipient,
              phone_enc = :phone, road_ko_enc = :roadKo, road_en_enc = :roadEn,
              detail_enc = :detail, postal_code = :postal, is_default = :def,
              updated_at = now()
            WHERE public_id = :pid AND user_id = :uid
            """)
        .param("pid", publicId)
        .param("uid", userId)
        .param("country", f.countryCode())
        .param("recipient", f.recipientEnc())
        .param("phone", f.phoneEnc())
        .param("roadKo", f.roadKoEnc())
        .param("roadEn", f.roadEnEnc())
        .param("detail", f.detailEnc())
        .param("postal", f.postalCode())
        .param("def", f.isDefault())
        .update();
  }

  int delete(UUID publicId, long userId) {
    return jdbc.sql("DELETE FROM address WHERE public_id = :pid AND user_id = :uid")
        .param("pid", publicId)
        .param("uid", userId)
        .update();
  }
}
