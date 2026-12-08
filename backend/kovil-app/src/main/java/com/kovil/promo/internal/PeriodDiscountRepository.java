package com.kovil.promo.internal;

import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Seller period discount SQL. Parameterized JdbcClient only. */
@Repository
class PeriodDiscountRepository {

  private static final String COLUMNS =
      "id, product_public_id, seller_user_id, percent, pre_discount_price_krw,"
          + " prior_compare_at_krw, starts_at, ends_at, status";

  private final JdbcClient jdbc;

  PeriodDiscountRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  void insert(PeriodDiscount d) {
    jdbc.sql(
            "INSERT INTO seller_period_discount ("
                + COLUMNS
                + ") VALUES (:id, :product, :seller, :percent, :pre, :prior, :starts, :ends,"
                + " :status)")
        .param("id", d.id())
        .param("product", d.productPublicId())
        .param("seller", d.sellerUserId())
        .param("percent", d.percent())
        .param("pre", d.prePriceKrw())
        .param("prior", d.priorCompareAtKrw(), Types.BIGINT)
        .param("starts", Timestamp.from(d.startsAt()))
        .param("ends", Timestamp.from(d.endsAt()))
        .param("status", d.status())
        .update();
  }

  void setStatus(UUID id, String status) {
    jdbc.sql("UPDATE seller_period_discount SET status = :status WHERE id = :id")
        .param("status", status)
        .param("id", id)
        .update();
  }

  Optional<PeriodDiscount> findOwned(UUID id, long sellerUserId) {
    return jdbc.sql(
            "SELECT "
                + COLUMNS
                + " FROM seller_period_discount"
                + " WHERE id = :id AND seller_user_id = :seller")
        .param("id", id)
        .param("seller", sellerUserId)
        .query((rs, n) -> map(rs))
        .optional();
  }

  Optional<PeriodDiscount> findOpenForProduct(UUID productPublicId) {
    return jdbc.sql(
            "SELECT "
                + COLUMNS
                + " FROM seller_period_discount"
                + " WHERE product_public_id = :product AND status IN ('SCHEDULED','ACTIVE')")
        .param("product", productPublicId)
        .query((rs, n) -> map(rs))
        .optional();
  }

  List<PeriodDiscount> listForProduct(UUID productPublicId, long sellerUserId) {
    return jdbc.sql(
            "SELECT "
                + COLUMNS
                + " FROM seller_period_discount"
                + " WHERE product_public_id = :product AND seller_user_id = :seller"
                + " ORDER BY created_at DESC, id")
        .param("product", productPublicId)
        .param("seller", sellerUserId)
        .query((rs, n) -> map(rs))
        .list();
  }

  /**
   * Open discounts that must start or end by {@code now}, row-locked; skips rows another sweep
   * holds.
   */
  List<PeriodDiscount> lockDue(Instant now, int limit) {
    return jdbc.sql(
            "SELECT "
                + COLUMNS
                + " FROM seller_period_discount"
                + " WHERE (status = 'SCHEDULED' AND starts_at <= :now)"
                + " OR (status = 'ACTIVE' AND ends_at <= :now)"
                + " ORDER BY ends_at LIMIT :lim FOR UPDATE SKIP LOCKED")
        .param("now", Timestamp.from(now))
        .param("lim", limit)
        .query((rs, n) -> map(rs))
        .list();
  }

  private static PeriodDiscount map(java.sql.ResultSet rs) throws java.sql.SQLException {
    return new PeriodDiscount(
        rs.getObject("id", UUID.class),
        rs.getObject("product_public_id", UUID.class),
        rs.getLong("seller_user_id"),
        rs.getInt("percent"),
        rs.getLong("pre_discount_price_krw"),
        rs.getObject("prior_compare_at_krw", Long.class),
        rs.getTimestamp("starts_at").toInstant(),
        rs.getTimestamp("ends_at").toInstant(),
        rs.getString("status"));
  }
}
