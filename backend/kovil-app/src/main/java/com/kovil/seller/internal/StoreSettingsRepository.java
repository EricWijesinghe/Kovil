package com.kovil.seller.internal;

import com.kovil.seller.api.SellerStoreDtos.DelistingRequestView;
import com.kovil.seller.api.SellerStoreDtos.StoreSettingsView;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** JdbcClient access to seller_store_settings and seller_delisting_request. Parameterized only. */
@Repository
class StoreSettingsRepository {

  private static final String SETTINGS_COLUMNS =
      "intro_ko, intro_en, shipping_fee_krw, free_shipping_min_krw, return_address,"
          + " return_fee_krw, alimtalk_phone, dispatch_deadline_days, updated_at";

  private final JdbcClient jdbc;

  StoreSettingsRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /**
   * Each listed product's own 배송비 (null = store default), only for this seller's products; unknown
   * or foreign ids are skipped.
   */
  List<Long> productFees(long sellerId, Collection<UUID> productIds) {
    if (productIds.isEmpty()) {
      return List.of();
    }
    return jdbc.sql(
            "SELECT shipping_fee_krw FROM products WHERE seller_id = :seller"
                + " AND public_id IN (:ids)")
        .param("seller", sellerId)
        .param("ids", List.copyOf(productIds))
        .query((rs, n) -> rs.getObject(1, Long.class))
        .list();
  }

  Optional<StoreSettingsView> find(long userId) {
    return jdbc.sql(
            "SELECT " + SETTINGS_COLUMNS + " FROM seller_store_settings WHERE user_id = :uid")
        .param("uid", userId)
        .query((rs, n) -> mapSettings(rs))
        .optional();
  }

  void upsert(long userId, StoreSettingsView s) {
    jdbc.sql(
            """
            INSERT INTO seller_store_settings (user_id, intro_ko, intro_en, shipping_fee_krw,
              free_shipping_min_krw, return_address, return_fee_krw, alimtalk_phone,
              dispatch_deadline_days, updated_at)
            VALUES (:uid, :introKo, :introEn, :fee, :threshold, :returnAddress, :returnFee,
              :phone, :dispatch, now())
            ON CONFLICT (user_id) DO UPDATE SET
              intro_ko = EXCLUDED.intro_ko, intro_en = EXCLUDED.intro_en,
              shipping_fee_krw = EXCLUDED.shipping_fee_krw,
              free_shipping_min_krw = EXCLUDED.free_shipping_min_krw,
              return_address = EXCLUDED.return_address, return_fee_krw = EXCLUDED.return_fee_krw,
              alimtalk_phone = EXCLUDED.alimtalk_phone,
              dispatch_deadline_days = EXCLUDED.dispatch_deadline_days, updated_at = now()
            """)
        .param("uid", userId)
        .param("introKo", s.introKo())
        .param("introEn", s.introEn())
        .param("fee", s.shippingFeeKrw())
        .param("threshold", s.freeShippingMinKrw(), Types.BIGINT)
        .param("returnAddress", s.returnAddress())
        .param("returnFee", s.returnFeeKrw())
        .param("phone", s.alimtalkPhone())
        .param("dispatch", s.dispatchDeadlineDays())
        .update();
  }

  DelistingRequestView insertDelisting(long sellerId, String reason) {
    return jdbc.sql(
            "INSERT INTO seller_delisting_request (seller_id, reason) VALUES (:sid, :reason)"
                + " RETURNING id, status, requested_at")
        .param("sid", sellerId)
        .param("reason", reason)
        .query((rs, n) -> mapDelisting(rs))
        .single();
  }

  private static StoreSettingsView mapSettings(ResultSet rs) throws SQLException {
    long threshold = rs.getLong("free_shipping_min_krw");
    Long freeShippingMin = rs.wasNull() ? null : threshold;
    return new StoreSettingsView(
        rs.getString("intro_ko"),
        rs.getString("intro_en"),
        rs.getLong("shipping_fee_krw"),
        freeShippingMin,
        rs.getString("return_address"),
        rs.getLong("return_fee_krw"),
        rs.getString("alimtalk_phone"),
        rs.getInt("dispatch_deadline_days"),
        rs.getTimestamp("updated_at").toInstant());
  }

  private static DelistingRequestView mapDelisting(ResultSet rs) throws SQLException {
    Instant requestedAt = rs.getTimestamp("requested_at").toInstant();
    return new DelistingRequestView(rs.getLong("id"), rs.getString("status"), requestedAt);
  }
}
