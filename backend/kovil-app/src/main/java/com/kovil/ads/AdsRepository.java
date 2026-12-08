package com.kovil.ads;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Campaign, flight and creative persistence for the staff side of the ad platform. */
@Repository
class AdsRepository {

  static final String CAMPAIGN_COLUMNS =
      """
      id, name, owner_type, owner_id, partner_id, pricing_model, bid_krw, cpa_cap_krw,
      budget_krw, spent_krw, pacing, start_at, end_at, status, created_at
      """;

  private final JdbcClient jdbc;

  AdsRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  void insertCampaign(CampaignDraft d) {
    jdbc.sql(
            """
            INSERT INTO ad_campaign (id, name, owner_type, owner_id, partner_id, pricing_model,
              bid_krw, cpa_cap_krw, budget_krw, pacing, start_at, end_at)
            VALUES (:id, :name, :ownerType, :ownerId, :partnerId, :pricing, :bid, :cpaCap,
              :budget, :pacing, :start, :end)
            """)
        .param("id", d.id())
        .param("name", d.name())
        .param("ownerType", d.ownerType())
        .param("ownerId", d.ownerId())
        .param("partnerId", d.partnerId())
        .param("pricing", d.pricingModel().name())
        .param("bid", d.bidKrw())
        .param("cpaCap", d.cpaCapKrw())
        .param("budget", d.budgetKrw())
        .param("pacing", d.pacing())
        .param("start", java.sql.Timestamp.from(d.startAt()))
        .param("end", java.sql.Timestamp.from(d.endAt()))
        .update();
  }

  Optional<CampaignRow> findCampaign(UUID id) {
    return jdbc.sql("SELECT " + CAMPAIGN_COLUMNS + " FROM ad_campaign WHERE id = :id")
        .param("id", id)
        .query((rs, n) -> mapCampaign(rs))
        .optional();
  }

  /** Seller-scoped lookup. A campaign owned by anyone else is simply not found. */
  Optional<CampaignRow> findSellerCampaign(String sellerId, UUID id) {
    return jdbc.sql(
            "SELECT "
                + CAMPAIGN_COLUMNS
                + " FROM ad_campaign WHERE id = :id AND owner_type = 'SELLER' AND owner_id = :owner")
        .param("id", id)
        .param("owner", sellerId)
        .query((rs, n) -> mapCampaign(rs))
        .optional();
  }

  /** Newest first. Unpaged: a seller's campaign count is expected to stay small. */
  List<CampaignRow> listSellerCampaigns(String sellerId, int limit) {
    return jdbc.sql(
            "SELECT "
                + CAMPAIGN_COLUMNS
                + " FROM ad_campaign WHERE owner_type = 'SELLER' AND owner_id = :owner"
                + " ORDER BY created_at DESC, id DESC LIMIT :limit")
        .param("owner", sellerId)
        .param("limit", limit)
        .query((rs, n) -> mapCampaign(rs))
        .list();
  }

  boolean updateStatus(UUID id, String status) {
    return jdbc.sql("UPDATE ad_campaign SET status = :s WHERE id = :id")
            .param("s", status)
            .param("id", id)
            .update()
        == 1;
  }

  void updateCampaign(UUID id, CampaignUpdate u) {
    jdbc.sql(
            """
            UPDATE ad_campaign SET name = :name, bid_krw = :bid, cpa_cap_krw = :cpaCap,
              budget_krw = :budget, pacing = :pacing, start_at = :start, end_at = :end,
              status = :status
            WHERE id = :id
            """)
        .param("id", id)
        .param("name", u.name())
        .param("bid", u.bidKrw())
        .param("cpaCap", u.cpaCapKrw())
        .param("budget", u.budgetKrw())
        .param("pacing", u.pacing())
        .param("start", java.sql.Timestamp.from(u.startAt()))
        .param("end", java.sql.Timestamp.from(u.endAt()))
        .param("status", u.status())
        .update();
  }

  void insertFlight(
      UUID id, UUID campaignId, AdPlacement placement, List<String> locales, int weight) {
    jdbc.sql(
            """
            INSERT INTO ad_flight (id, campaign_id, placement, locales, weight)
            VALUES (:id, :c, :p, :l, :w)
            """)
        .param("id", id)
        .param("c", campaignId)
        .param("p", placement.name())
        .param("l", locales.toArray(String[]::new))
        .param("w", weight)
        .update();
  }

  void insertCreative(CreativeDraft d) {
    jdbc.sql(
            """
            INSERT INTO ad_creative (id, campaign_id, kind, variant, locale, payload, created_by)
            VALUES (:id, :c, :kind, :variant, :locale, CAST(:payload AS jsonb), :by)
            """)
        .param("id", d.id())
        .param("c", d.campaignId())
        .param("kind", d.kind())
        .param("variant", d.variant())
        .param("locale", d.locale())
        .param("payload", d.payloadJson())
        .param("by", d.createdBy())
        .update();
  }

  /** Moves a REVIEW creative to APPROVED or REJECTED. Only undecided rows change. */
  boolean decideCreative(UUID id, String decision) {
    return jdbc.sql(
                "UPDATE ad_creative SET review_status = :d WHERE id = :id AND review_status = 'REVIEW'")
            .param("d", decision)
            .param("id", id)
            .update()
        == 1;
  }

  static CampaignRow mapCampaign(ResultSet rs) throws SQLException {
    return new CampaignRow(
        rs.getObject("id", UUID.class),
        rs.getString("name"),
        rs.getString("owner_type"),
        rs.getString("owner_id"),
        rs.getString("partner_id"),
        rs.getString("pricing_model"),
        rs.getLong("bid_krw"),
        nullableLong(rs, "cpa_cap_krw"),
        rs.getLong("budget_krw"),
        rs.getLong("spent_krw"),
        rs.getString("pacing"),
        rs.getTimestamp("start_at").toInstant(),
        rs.getTimestamp("end_at").toInstant(),
        rs.getString("status"),
        rs.getTimestamp("created_at").toInstant());
  }

  static Long nullableLong(ResultSet rs, String column) throws SQLException {
    long v = rs.getLong(column);
    return rs.wasNull() ? null : v;
  }

  /** Campaign as stored. */
  record CampaignRow(
      UUID id,
      String name,
      String ownerType,
      String ownerId,
      String partnerId,
      String pricingModel,
      long bidKrw,
      Long cpaCapKrw,
      long budgetKrw,
      long spentKrw,
      String pacing,
      Instant startAt,
      Instant endAt,
      String status,
      Instant createdAt) {}

  /** Validated campaign input, ids already assigned. */
  record CampaignDraft(
      UUID id,
      String name,
      String ownerType,
      String ownerId,
      String partnerId,
      AdPricingModel pricingModel,
      long bidKrw,
      Long cpaCapKrw,
      long budgetKrw,
      String pacing,
      Instant startAt,
      Instant endAt) {}

  /** Validated mutable campaign fields after a partial update merge. */
  record CampaignUpdate(
      String name,
      long bidKrw,
      Long cpaCapKrw,
      long budgetKrw,
      String pacing,
      Instant startAt,
      Instant endAt,
      String status) {}

  /** Validated creative input. Payload is already checked and serialised. */
  record CreativeDraft(
      UUID id,
      UUID campaignId,
      String kind,
      String variant,
      String locale,
      String payloadJson,
      long createdBy) {}
}
