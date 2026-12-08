package com.kovil.ads.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import tools.jackson.databind.JsonNode;

/** Request and response bodies for the ad platform endpoints. */
public final class AdsDtos {

  private AdsDtos() {}

  public record CampaignRequest(
      String name,
      String ownerType,
      String ownerId,
      String partnerId,
      String pricingModel,
      Long bidKrw,
      Long cpaCapKrw,
      long budgetKrw,
      String pacing,
      Instant startAt,
      Instant endAt) {}

  /** Partial update. Null fields keep their stored value. Pricing model and owner are immutable. */
  public record CampaignPatch(
      String name,
      Long bidKrw,
      Long cpaCapKrw,
      Long budgetKrw,
      String pacing,
      Instant startAt,
      Instant endAt,
      String status) {}

  /** Campaign as served to staff. spentKrw is the running total charged so far. */
  public record CampaignView(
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
      String status) {}

  /** Creative as served to staff. payload carries headline/cta/imageUrl/ctaUrl or html. */
  public record CreativeView(
      UUID id,
      String kind,
      String variant,
      String locale,
      String review,
      long impressions,
      long clicks,
      JsonNode payload) {}

  /**
   * Per-variant funnel. ctr is clicks/impressions, cvr is conversions/clicks; null when the
   * denominator is 0.
   */
  public record VariantResult(
      String variant,
      long impressions,
      long clicks,
      long conversions,
      long spendKrw,
      Double ctr,
      Double cvr) {}

  public record StatusRequest(String status) {}

  /**
   * Seller create: CPC only, served in the seller promotion slot. Owner is taken from the session.
   */
  public record SellerCampaignRequest(
      String name, long bidKrw, long budgetKrw, Instant startAt, Instant endAt) {}

  /** Seller partial update. status is ACTIVE or PAUSED. Null fields keep their stored value. */
  public record SellerCampaignPatch(String name, Long bidKrw, Long budgetKrw, String status) {}

  public record FlightRequest(String placement, List<String> locales, Integer weight) {}

  /** kind BLOCK uses headline/cta/imageUrl/ctaUrl; kind HTML uses html. */
  public record CreativeRequest(
      String kind,
      String variant,
      String locale,
      String headline,
      String cta,
      String imageUrl,
      String ctaUrl,
      String html) {}

  public record ReviewRequest(boolean approve) {}

  public record IdResponse(UUID id) {}

  /** Served creative. For HTML, payload.html is embedded in the sandboxed iframe by the client. */
  public record ServeResponse(UUID serveId, String kind, String variant, JsonNode payload) {}

  public record EventRequest(UUID serveId, String kind) {}

  public record ConversionRequest(UUID serveId, String conversionRef, long amountKrw) {}
}
