package com.kovil.ads;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Hot path for serving and event intake: candidates, serves, deduped events, charges. */
@Repository
class ServeRepository {

  private static final String CANDIDATE_SQL =
      """
      SELECT c.id AS campaign_id, cr.id AS creative_id, cr.variant, cr.kind, cr.payload::text AS payload,
             c.pricing_model, c.bid_krw, c.budget_krw, c.spent_krw, c.pacing, c.start_at, c.end_at,
             f.weight, cr.impressions, cr.clicks
        FROM ad_flight f
        JOIN ad_campaign c ON c.id = f.campaign_id
        JOIN ad_creative cr ON cr.campaign_id = c.id AND cr.review_status = 'APPROVED'
       WHERE f.placement = :placement
         AND c.status = 'ACTIVE'
         AND now() BETWEEN c.start_at AND c.end_at
         AND c.spent_krw < c.budget_krw
         AND c.pricing_model IN (:models)
         AND (cr.locale IS NULL OR cr.locale = :locale)
         AND (cardinality(f.locales) = 0 OR CAST(:locale AS text) = ANY (f.locales))
      """;

  private final JdbcClient jdbc;

  ServeRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  List<Candidate> findCandidates(AdPlacement placement, String locale) {
    List<String> models = placement.auctioned() ? List.of("CPC") : List.of("FIXED", "CPA");
    return jdbc.sql(CANDIDATE_SQL)
        .param("placement", placement.name())
        .param("models", models)
        .param("locale", locale)
        .query((rs, n) -> mapCandidate(rs))
        .list();
  }

  void insertServe(
      UUID id,
      UUID campaignId,
      UUID creativeId,
      AdPlacement placement,
      String variant,
      long priceKrw) {
    jdbc.sql(
            """
            INSERT INTO ad_serve (id, campaign_id, creative_id, placement, variant, price_krw)
            VALUES (:id, :c, :cr, :p, :v, :price)
            """)
        .param("id", id)
        .param("c", campaignId)
        .param("cr", creativeId)
        .param("p", placement.name())
        .param("v", variant)
        .param("price", priceKrw)
        .update();
  }

  Optional<String> findServedHtml(UUID serveId) {
    return jdbc.sql(
            """
            SELECT cr.payload ->> 'html'
              FROM ad_serve s JOIN ad_creative cr ON cr.id = s.creative_id
             WHERE s.id = :id AND cr.kind = 'HTML'
            """)
        .param("id", serveId)
        .query(String.class)
        .optional();
  }

  Optional<ServeRow> findServe(UUID id) {
    return jdbc.sql(
            """
            SELECT s.id, s.campaign_id, s.creative_id, s.placement, s.price_krw, s.served_at,
                   c.pricing_model, c.bid_krw, c.cpa_cap_krw
              FROM ad_serve s JOIN ad_campaign c ON c.id = s.campaign_id
             WHERE s.id = :id
            """)
        .param("id", id)
        .query((rs, n) -> mapServe(rs))
        .optional();
  }

  /** True when the row was new. A repeated (serve, kind) pair is a duplicate and returns false. */
  boolean insertEvent(UUID serveId, String kind) {
    return jdbc.sql(
                """
            INSERT INTO ad_event (id, serve_id, kind) VALUES (:id, :s, :k)
            ON CONFLICT (serve_id, kind) DO NOTHING
            """)
            .param("id", com.kovil.shared.id.Ids.newUuidV7())
            .param("s", serveId)
            .param("k", kind)
            .update()
        == 1;
  }

  /** Atomic debit: fails (false) when the charge would push spend past budget. */
  boolean charge(UUID campaignId, long amountKrw) {
    return jdbc.sql(
                """
            UPDATE ad_campaign SET spent_krw = spent_krw + :a
             WHERE id = :id AND spent_krw + :a <= budget_krw
            """)
            .param("a", amountKrw)
            .param("id", campaignId)
            .update()
        == 1;
  }

  void bumpCreativeCounter(UUID creativeId, boolean click) {
    String column = click ? "clicks" : "impressions";
    jdbc.sql("UPDATE ad_creative SET " + column + " = " + column + " + 1 WHERE id = :id")
        .param("id", creativeId)
        .update();
  }

  /** True when the conversion was new. The conversion_ref is the idempotency key. */
  boolean insertConversion(UUID serveId, String conversionRef, long amountKrw) {
    return jdbc.sql(
                """
            INSERT INTO ad_conversion (id, serve_id, conversion_ref, amount_krw)
            VALUES (:id, :s, :ref, :amt)
            ON CONFLICT (conversion_ref) DO NOTHING
            """)
            .param("id", com.kovil.shared.id.Ids.newUuidV7())
            .param("s", serveId)
            .param("ref", conversionRef)
            .param("amt", amountKrw)
            .update()
        == 1;
  }

  private static Candidate mapCandidate(ResultSet rs) throws SQLException {
    return new Candidate(
        rs.getObject("campaign_id", UUID.class),
        rs.getObject("creative_id", UUID.class),
        rs.getString("variant"),
        rs.getString("kind"),
        rs.getString("payload"),
        rs.getString("pricing_model"),
        rs.getLong("bid_krw"),
        rs.getLong("budget_krw"),
        rs.getLong("spent_krw"),
        rs.getString("pacing"),
        rs.getTimestamp("start_at").toInstant(),
        rs.getTimestamp("end_at").toInstant(),
        rs.getInt("weight"),
        rs.getLong("impressions"),
        rs.getLong("clicks"));
  }

  private static ServeRow mapServe(ResultSet rs) throws SQLException {
    return new ServeRow(
        rs.getObject("id", UUID.class),
        rs.getObject("campaign_id", UUID.class),
        rs.getObject("creative_id", UUID.class),
        AdPlacement.valueOf(rs.getString("placement")),
        rs.getLong("price_krw"),
        rs.getTimestamp("served_at").toInstant(),
        AdPricingModel.valueOf(rs.getString("pricing_model")),
        rs.getLong("bid_krw"),
        AdsRepository.nullableLong(rs, "cpa_cap_krw"));
  }

  /** Eligible creative with the campaign fields the auction and pacing need. */
  record Candidate(
      UUID campaignId,
      UUID creativeId,
      String variant,
      String kind,
      String payload,
      String pricingModel,
      long bidKrw,
      long budgetKrw,
      long spentKrw,
      String pacing,
      Instant startAt,
      Instant endAt,
      int weight,
      long impressions,
      long clicks) {}

  /** A serve as recorded, joined with its campaign's pricing. */
  record ServeRow(
      UUID id,
      UUID campaignId,
      UUID creativeId,
      AdPlacement placement,
      long priceKrw,
      Instant servedAt,
      AdPricingModel pricingModel,
      long bidKrw,
      Long cpaCapKrw) {}
}
