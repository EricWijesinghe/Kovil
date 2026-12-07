package com.kovil.settlement.api;

import static com.kovil.settlement.api.SettlementPermissions.RECONCILE;

import com.kovil.settlement.internal.ReconBreakService;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/admin/settlement")
public class AdminReconBreakController {

  private final ReconBreakService breaks;

  AdminReconBreakController(ReconBreakService breaks) {
    this.breaks = breaks;
  }

  @GetMapping("/recon-breaks")
  @PreAuthorize("hasAuthority('" + RECONCILE + "')")
  public List<ReconBreakView> list(
      @RequestParam(value = "status", defaultValue = "OPEN") String status,
      @RequestParam(value = "limit", required = false) Integer limit) {
    return breaks.list(status, limit);
  }
}
