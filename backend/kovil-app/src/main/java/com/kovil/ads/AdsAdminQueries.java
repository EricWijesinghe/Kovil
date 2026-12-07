package com.kovil.ads;

import com.kovil.ads.AdsRepository.CampaignRow;
import com.kovil.ads.api.AdsDtos.CreativeView;
import com.kovil.ads.api.AdsDtos.VariantResult;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

/** Read-side SQL for the staff console: campaign list, creatives and per-variant funnel. */
@Repository
class AdsAdminQueries {

  /** Campaign list filters. A null field means no filter. */
  record CampaignFilter(String status, String placement, String partner) {}

  /** Keyset position after the last returned row, ordered by created_at desc, id desc. */
  record Keyset(Instant createdAt, UUID id) {}

  private final JdbcClient jdbc;

  AdsAdminQueries(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /**
   * Fetches up to {@code limit} campaigns strictly after {@code after}. Caller passes limit + 1.
   */
  List<CampaignRow> listCampaigns(CampaignFilter f, Keyset after, int limit) {
    return jdbc.sql(
            "SELECT "
                + AdsRepository.CAMPAIGN_COLUMNS.replace("id,", "c.id,")
                + """
                FROM ad_campaign c
                WHERE (CAST(:status AS TEXT) IS NULL OR c.status = :status)
                  AND (CAST(:partner AS TEXT) IS NULL OR c.partner_id = :partner)
                  AND (CAST(:placement AS TEXT) IS NULL OR EXISTS (
                        SELECT 1 FROM ad_flight f
                        WHERE f.campaign_id = c.id AND f.placement = :placement))
                  AND (CAST(:afterTs AS TIMESTAMPTZ) IS NULL
                        OR (c.created_at, c.id) < (CAST(:afterTs AS TIMESTAMPTZ), CAST(:afterId AS UUID)))
                ORDER BY c.created_at DESC, c.id DESC
                LIMIT :limit
                """)
        .param("status", f.status())
        .param("partner", f.partner())
        .param("placement", f.placement())
        .param("afterTs", after == null ? null : Timestamp.from(after.createdAt()))
        .param("afterId", after == null ? null : after.id())
        .param("limit", limit)
        .query((rs, n) -> AdsRepository.mapCampaign(rs))
        .list();
  }

  List<CreativeView> listCreatives(UUID campaignId) {
    return jdbc.sql(
            """
            SELECT id, kind, variant, locale, review_status, impressions, clicks, payload::text AS payload
            FROM ad_creative WHERE campaign_id = :id ORDER BY created_at, id
            """)
        .param("id", campaignId)
        .query((rs, n) -> mapCreative(rs))
        .list();
  }

  /**
   * Funnel per variant. Spend follows the charge rule: CPC pays per click, FIXED per impression,
   * CPA per conversion at min(bid, cap) or the cap alone when no bid is set.
   */
  List<VariantResult> variantFunnel(UUID campaignId) {
    return jdbc.sql(
            """
            SELECT variant,
              CAST(SUM(imp) AS BIGINT) AS impressions,
              CAST(SUM(clk) AS BIGINT) AS clicks,
              CAST(SUM(conv) AS BIGINT) AS conversions,
              CAST(SUM(CASE pricing
                WHEN 'CPC' THEN clk * price
                WHEN 'FIXED' THEN imp * price
                ELSE conv * payout END) AS BIGINT) AS spend
            FROM (
              SELECT s.variant, s.price_krw AS price, c.pricing_model AS pricing,
                (SELECT COUNT(*) FROM ad_event e WHERE e.serve_id = s.id AND e.kind = 'IMPRESSION') AS imp,
                (SELECT COUNT(*) FROM ad_event e WHERE e.serve_id = s.id AND e.kind = 'CLICK') AS clk,
                (SELECT COUNT(*) FROM ad_conversion v WHERE v.serve_id = s.id) AS conv,
                CASE WHEN c.cpa_cap_krw IS NULL THEN c.bid_krw
                     WHEN c.bid_krw > 0 THEN LEAST(c.cpa_cap_krw, c.bid_krw)
                     ELSE c.cpa_cap_krw END AS payout
              FROM ad_serve s JOIN ad_campaign c ON c.id = s.campaign_id
              WHERE s.campaign_id = :id
            ) t
            GROUP BY variant
            ORDER BY variant
            """)
        .param("id", campaignId)
        .query((rs, n) -> mapVariant(rs))
        .list();
  }

  Optional<Keyset> noKeyset() {
    return Optional.empty();
  }

  private static CreativeView mapCreative(ResultSet rs) throws SQLException {
    return new CreativeView(
        rs.getObject("id", UUID.class),
        rs.getString("kind"),
        rs.getString("variant"),
        rs.getString("locale"),
        rs.getString("review_status"),
        rs.getLong("impressions"),
        rs.getLong("clicks"),
        JsonMapper.shared().readTree(rs.getString("payload")));
  }

  private static VariantResult mapVariant(ResultSet rs) throws SQLException {
    long impressions = rs.getLong("impressions");
    long clicks = rs.getLong("clicks");
    long conversions = rs.getLong("conversions");
    return new VariantResult(
        rs.getString("variant"), impressions, clicks, conversions, rs.getLong("spend"), null, null);
  }
}
