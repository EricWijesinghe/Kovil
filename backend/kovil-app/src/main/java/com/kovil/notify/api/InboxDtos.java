package com.kovil.notify.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Wire shapes for the customer inbox. Field names follow packages/api/openapi.yaml (pending). */
public final class InboxDtos {

  private InboxDtos() {}

  public record Item(
      UUID id,
      InboxKind kind,
      NotifyCategory category,
      String title,
      String body,
      String deepLink,
      Instant createdAt,
      boolean read,
      String imageUrl,
      Integer discountPercent) {

    /** A row as stored: no photo or discount rate until the service enriches a deal row. */
    public Item(
        UUID id,
        InboxKind kind,
        NotifyCategory category,
        String title,
        String body,
        String deepLink,
        Instant createdAt,
        boolean read) {
      this(id, kind, category, title, body, deepLink, createdAt, read, null, null);
    }
  }

  /** {@code nextCursor} is the id to pass as {@code before}; null on the last page. */
  public record Page(List<Item> items, long unreadCount, UUID nextCursor) {}

  public record UnreadCount(long count) {}

  public record ReadAll(long updated) {}
}
