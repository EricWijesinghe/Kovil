package com.kovil.analytics.api;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Request and response shapes for analytics endpoints. No buyer identifiers leave the module. */
public final class AnalyticsDtos {

  private AnalyticsDtos() {}

  /** Client batch. Nothing is stored unless {@code consent} is true. */
  public record IntakeBatch(boolean consent, UUID anonId, UUID clickId, List<ClientEvent> events) {}

  /** {@code type} is PRODUCT_VIEW or ADD_TO_CART. */
  public record ClientEvent(String type, Long productId) {}

  public record SellerDay(
      LocalDate day, long orders, long gmvKrw, long productViews, long addToCarts) {}

  /** {@code conversionRate} is orders / product views, null when there were no views. */
  public record SellerKpis(
      LocalDate from,
      LocalDate to,
      long orders,
      long gmvKrw,
      long productViews,
      long addToCarts,
      Double conversionRate,
      List<SellerDay> daily) {}

  public record FunnelStep(String eventType, long events, long sessions) {}

  public record OpsDay(LocalDate day, long placed, long paid, long cancelled, long paidGmvKrw) {}

  /**
   * Console dashboard KPIs. paidGmvTodayKrw reads the daily ops view, so it lags until the next
   * refresh.
   */
  public record AdminKpis(
      long pendingProducts,
      long liveProducts,
      long pendingSellers,
      long activeUsers,
      long newSignupsToday,
      long paidGmvTodayKrw) {}

  public record FunnelReport(
      LocalDate from, LocalDate to, List<FunnelStep> steps, List<OpsDay> ops) {}

  /** {@code share} is 0..1 of declared sign-ups; {@code highlighted} when above 10%. */
  public record NationalityShare(String code, long signups, double share, boolean highlighted) {}

  public record NationalityReport(
      LocalDate from, LocalDate to, long totalDeclared, List<NationalityShare> nationalities) {}

  /** One translated key from a review CSV upload. */
  public record ReviewEntry(String key, String translation) {}

  public record ReviewUploadResult(String locale, int accepted, int skipped) {}
}
