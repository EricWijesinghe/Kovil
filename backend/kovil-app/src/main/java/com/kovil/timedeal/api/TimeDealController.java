package com.kovil.timedeal.api;

import static com.kovil.timedeal.api.TimeDealPermissions.DEAL_READ;

import com.kovil.timedeal.api.TimeDealDtos.DealView;
import com.kovil.timedeal.internal.TimeDealQueryService;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Customer deals tab: live and upcoming time deals. */
@RestController
@RequestMapping("/v1/deals")
class TimeDealController {

  private final TimeDealQueryService queries;

  TimeDealController(TimeDealQueryService queries) {
    this.queries = queries;
  }

  @GetMapping
  @PreAuthorize("hasAuthority('" + DEAL_READ + "')")
  List<DealView> upcoming() {
    return queries.upcoming();
  }
}
