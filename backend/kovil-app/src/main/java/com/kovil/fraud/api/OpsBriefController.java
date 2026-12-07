package com.kovil.fraud.api;

import static com.kovil.fraud.api.FraudPermissions.OPS_BRIEF_READ;

import com.kovil.fraud.api.FraudDtos.BriefView;
import com.kovil.fraud.internal.OpsBriefService;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Owner daily brief: KPI and fraud summary, aggregates only. */
@RestController
@RequestMapping("/v1/admin/ops")
public class OpsBriefController {

  private final OpsBriefService briefs;

  public OpsBriefController(OpsBriefService briefs) {
    this.briefs = briefs;
  }

  @GetMapping("/brief")
  @PreAuthorize("hasAuthority('" + OPS_BRIEF_READ + "')")
  public BriefView brief(
      @RequestParam(name = "day", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate day) {
    return briefs.brief(day);
  }
}
