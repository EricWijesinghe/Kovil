package com.kovil.recs.api;

import java.util.List;
import java.util.UUID;

/** Request and response shapes for related products. */
public final class RecsDtos {

  private RecsDtos() {}

  public record RelatedItem(
      UUID id, String title, long priceKrw, String thumbnailUrl, String source) {}

  public record RelatedList(List<RelatedItem> items) {}
}
