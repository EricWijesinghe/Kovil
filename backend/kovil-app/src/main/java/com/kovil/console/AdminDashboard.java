package com.kovil.console;

import java.time.LocalDate;
import java.util.List;

/**
 * Console home: the open-work KPIs, the 14-day exception trend (KST days), and the 14-day commerce
 * series behind the sales and sign-up charts.
 */
public record AdminDashboard(Kpis kpis, List<DailyPoint> trend, Commerce commerce) {

  public record Kpis(
      long delayedReplyChats,
      long helpRequests,
      long trackingAnomalies,
      long reportedPosts,
      long sellerApplications,
      /** Products created today (KST). */
      long productsToday,
      /** Products created or edited today (KST): the "수정 포함" figure. */
      long productsTouchedToday,
      /** Share of today's new products already reviewed, 0-100. */
      int productsReviewedPct,
      /** Posts hidden by the report threshold and awaiting moderation. */
      long autoHiddenPosts,
      /** Invoice-monitor items by category (items, not distinct orders). */
      long trackingMissingEntry,
      long trackingNotCollected,
      long trackingOther,
      /** Seller-rejected claims the buyer escalated (도움 요청), still awaiting KOVIL. */
      long rejectionAppeals) {}

  public record DailyPoint(
      LocalDate date,
      long delayedReplyChats,
      long helpRequests,
      long reportedPosts,
      long sellerApplications) {}

  /**
   * Paid GMV and new customers per KST day over the window, with the payment-channel split and the
   * sign-up funnel shares (all 0-100).
   */
  public record Commerce(
      List<SalesDay> sales,
      int domesticCardPct,
      int overseasCardPct,
      int transferPct,
      List<SignupDay> signups,
      int surveyCompletePct,
      int firstPurchasePct) {}

  public record SalesDay(LocalDate date, long totalKrw) {}

  public record SignupDay(LocalDate date, long newCustomers) {}
}
