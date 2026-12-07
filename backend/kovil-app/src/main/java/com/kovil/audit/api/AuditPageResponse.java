package com.kovil.audit.api;

import com.kovil.audit.AuditRow;
import java.time.OffsetDateTime;
import java.util.List;

/** openapi AuditPage: newest first. nextCursor is null on the last page. */
public record AuditPageResponse(List<Entry> items, String nextCursor) {

  public record Entry(
      String id,
      OffsetDateTime occurredAt,
      String actorId,
      String actorRole,
      String action,
      String targetType,
      String targetId,
      String requestId,
      String before,
      String after) {}

  static AuditPageResponse of(List<AuditRow> rows, int size) {
    List<Entry> items = rows.stream().map(AuditPageResponse::entry).toList();
    String next = rows.size() < size ? null : String.valueOf(rows.getLast().seq());
    return new AuditPageResponse(items, next);
  }

  private static Entry entry(AuditRow r) {
    return new Entry(
        String.valueOf(r.id()),
        r.occurredAt(),
        r.actorPublicId() == null ? null : r.actorPublicId().toString(),
        r.actorRole() == null ? null : r.actorRole().name(),
        r.action(),
        r.targetType(),
        r.targetId(),
        r.requestId(),
        r.beforeJson(),
        r.afterJson());
  }
}
