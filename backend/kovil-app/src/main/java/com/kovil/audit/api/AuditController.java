package com.kovil.audit.api;

import com.kovil.audit.AuditQuery;
import com.kovil.audit.AuditRow;
import com.kovil.audit.AuditService;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Permissions;
import com.kovil.shared.web.RequestParams;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/admin/audit-logs")
class AuditController {

  private static final int DEFAULT_LIMIT = 50;

  private final AuditService service;

  AuditController(AuditService service) {
    this.service = service;
  }

  @GetMapping
  @PreAuthorize("hasAuthority('" + Permissions.AUDIT_READ + "')")
  AuditPageResponse list(
      Authentication authentication,
      @RequestParam(required = false) UUID actorId,
      @RequestParam(required = false) String action,
      @RequestParam(required = false) String targetType,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          OffsetDateTime from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          OffsetDateTime to,
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit) {
    Actor actor = Actor.from(authentication);
    AuditQuery query =
        new AuditQuery(
            actorId,
            RequestParams.blankToNull(action),
            RequestParams.blankToNull(targetType),
            from == null ? null : from.toInstant(),
            to == null ? null : to.toInstant(),
            RequestParams.longCursor(cursor));
    int size = limit == null ? DEFAULT_LIMIT : limit;
    List<AuditRow> rows = service.query(actor, query, size);
    return AuditPageResponse.of(rows, size);
  }
}
