package com.kovil.returns.api;

import com.kovil.returns.api.ReturnDtos.ReturnView;
import com.kovil.returns.internal.AdminReturnService;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Staff oversight of all return requests. Buyer ids and photo keys are not exposed. */
@RestController
@RequestMapping("/v1/admin/returns")
public class AdminReturnsController {

  private static final String READ = "hasAuthority('" + ReturnPermissions.ADMIN_READ + "')";

  private final AdminReturnService service;

  public AdminReturnsController(AdminReturnService service) {
    this.service = service;
  }

  @GetMapping
  @PreAuthorize(READ)
  public List<ReturnView> list(
      @RequestParam(name = "status", required = false) ReturnStatus status,
      @RequestParam(name = "kind", required = false) ReturnKind kind,
      @RequestParam(name = "limit", required = false) Integer limit) {
    return service.list(status, kind, limit);
  }

  /** Claims mediation queue: help-requested returns. */
  @GetMapping("/help-requests")
  @PreAuthorize(READ)
  public List<ReturnView> helpRequests(
      @RequestParam(name = "limit", required = false) Integer limit) {
    return service.helpRequests(limit);
  }

  @GetMapping("/{id}")
  @PreAuthorize(READ)
  public ReturnView get(@PathVariable("id") UUID id) {
    return service.get(id);
  }
}
