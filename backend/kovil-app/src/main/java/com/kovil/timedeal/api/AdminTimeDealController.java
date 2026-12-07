package com.kovil.timedeal.api;

import static com.kovil.timedeal.api.TimeDealPermissions.DEAL_MANAGE;

import com.kovil.shared.security.Actor;
import com.kovil.timedeal.api.TimeDealDtos.AddItemRequest;
import com.kovil.timedeal.api.TimeDealDtos.CreateDealRequest;
import com.kovil.timedeal.api.TimeDealDtos.DealView;
import com.kovil.timedeal.internal.TimeDealAdminService;
import com.kovil.timedeal.internal.TimeDealQueryService;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Staff deal manager: create slots, add SKUs at deal prices, cancel. */
@RestController
@RequestMapping("/v1/admin/deals")
class AdminTimeDealController {

  private static final String MANAGE = "hasAuthority('" + DEAL_MANAGE + "')";

  private final TimeDealAdminService admin;
  private final TimeDealQueryService queries;

  AdminTimeDealController(TimeDealAdminService admin, TimeDealQueryService queries) {
    this.admin = admin;
    this.queries = queries;
  }

  @GetMapping
  @PreAuthorize(MANAGE)
  List<DealView> list() {
    return queries.upcoming();
  }

  @PostMapping
  @PreAuthorize(MANAGE)
  @ResponseStatus(HttpStatus.CREATED)
  Map<String, UUID> create(Authentication authentication, @RequestBody CreateDealRequest request) {
    return Map.of("id", admin.createDeal(Actor.from(authentication), request));
  }

  @PostMapping("/{id}/items")
  @PreAuthorize(MANAGE)
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void addItem(@PathVariable UUID id, @RequestBody AddItemRequest request) {
    admin.addItem(id, request);
  }

  @PostMapping("/{id}/cancel")
  @PreAuthorize(MANAGE)
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void cancel(@PathVariable UUID id) {
    admin.cancel(id);
  }
}
