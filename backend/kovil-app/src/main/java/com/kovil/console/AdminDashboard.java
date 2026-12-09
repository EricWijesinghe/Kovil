package com.kovil.console;

import java.time.LocalDate;
import java.util.List;

/** Console home: five open-work KPIs and one point per day for the trend chart (KST days). */
public record AdminDashboard(Kpis kpis, List<DailyPoint> trend) {

  public record Kpis(
      long delayedReplyChats,
      long helpRequests,
      long trackingAnomalies,
      long reportedPosts,
      long sellerApplications) {}

  public record DailyPoint(
      LocalDate date,
      long delayedReplyChats,
      long helpRequests,
      long reportedPosts,
      long sellerApplications) {}
}
