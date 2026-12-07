package com.kovil.bundle.api;

import java.util.List;
import java.util.UUID;

/** Wire shapes for newcomer kit bundles. Stock is derived: units = min over components. */
public final class BundleDtos {

  public static final String LIVE = "LIVE";
  public static final String PAUSED = "PAUSED";

  private BundleDtos() {}

  public record ComponentDraft(UUID skuId, int qty) {}

  public record BundleDraft(
      String title, long priceKrw, String needSlug, List<ComponentDraft> components) {}

  public record StatusChange(String status) {}

  public record ComponentLine(
      UUID skuId, String productTitle, String size, String color, int qty) {}

  public record BundleSummary(UUID id, String title, long priceKrw, int units) {}

  public record BundleDetail(
      UUID id,
      String title,
      long priceKrw,
      String needSlug,
      String status,
      int units,
      List<ComponentLine> components) {}

  public record BundleList(List<BundleSummary> items) {}
}
