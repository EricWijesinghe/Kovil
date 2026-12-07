package com.kovil.catalog.api;

import com.kovil.bundle.api.BundleDtos.BundleSummary;
import com.kovil.catalog.api.CatalogDtos.Category;
import java.util.List;
import java.util.Map;

/** Wire shapes for the newcomer hub and category attribute schemas. */
public final class NewcomerDtos {

  private NewcomerDtos() {}

  public record NeedSummary(String slug, String name) {}

  public record NeedList(List<NeedSummary> items) {}

  public record NeedDetail(
      String slug, String name, List<Category> categories, List<BundleSummary> bundles) {}

  public record AttributeSpecDto(
      String key,
      String valueType,
      List<String> enumValues,
      boolean required,
      String legalBasis,
      Map<String, String> label) {}

  public record AttributeSchema(String categorySlug, List<AttributeSpecDto> attributes) {}

  public record AttributeSet(Map<String, Object> attributes) {}
}
