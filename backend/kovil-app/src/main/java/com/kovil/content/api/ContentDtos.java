package com.kovil.content.api;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Request and response bodies for CMS pages. Localised text is keyed by BCP 47 locale. */
public final class ContentDtos {

  private ContentDtos() {}

  /** Blocks are maps with a "type" of heading, paragraph, image or link. */
  public record PageRequest(
      String kind,
      String slug,
      Map<String, String> title,
      Map<String, List<Map<String, Object>>> body,
      Map<String, String> seoMeta,
      Instant publishAt) {}

  public record IdResponse(UUID id) {}

  public record StatusRequest(String status) {}

  public record PageView(
      UUID id,
      String kind,
      String slug,
      String status,
      Map<String, String> title,
      Map<String, List<Map<String, Object>>> body,
      Map<String, String> seoMeta,
      Instant publishAt) {}
}
