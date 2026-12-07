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
      long bidKrw,
      Long cpaCapKrw,
      long budgetKrw,
      String pacing,
      Instant startAt,
      Instant endAt) {}

  public record StatusRequest(String status) {}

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
