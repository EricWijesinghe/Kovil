package com.kovil.telecom.api;

import com.kovil.telecom.api.TelecomDtos.CommissionSummary;
import com.kovil.telecom.api.TelecomDtos.ListingActiveRequest;
import com.kovil.telecom.api.TelecomDtos.ListingCreateRequest;
import com.kovil.telecom.api.TelecomDtos.ListingView;
import com.kovil.telecom.api.TelecomDtos.PartnerConfigRequest;
import com.kovil.telecom.api.TelecomDtos.PartnerView;
import com.kovil.telecom.internal.AdminService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Staff configuration of partners, listings and the commission ledger. Partners start disabled. */
@RestController
@RequestMapping("/v1/admin/telecom")
public class TelecomAdminController {

  private final AdminService admin;

  public TelecomAdminController(AdminService admin) {
    this.admin = admin;
  }

  @PutMapping("/partners/{code}")
  @PreAuthorize("hasAuthority('" + TelecomPermissions.PARTNER_WRITE + "')")
  public PartnerView configure(
      @PathVariable String code, @Valid @RequestBody PartnerConfigRequest body) {
    return admin.configure(code, body);
  }

  @PostMapping("/partners/{code}/listings")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('" + TelecomPermissions.PARTNER_WRITE + "')")
  public ListingView createListing(
      @PathVariable String code, @Valid @RequestBody ListingCreateRequest body) {
    return admin.createListing(code, body);
  }

  @PatchMapping("/listings/{id}/active")
  @PreAuthorize("hasAuthority('" + TelecomPermissions.PARTNER_WRITE + "')")
  public void setActive(@PathVariable UUID id, @RequestBody ListingActiveRequest body) {
    admin.setListingActive(id, body.active());
  }

  @GetMapping("/commissions/summary")
  @PreAuthorize("hasAuthority('" + TelecomPermissions.PARTNER_READ + "')")
  public List<CommissionSummary> commissions() {
    return admin.commissionSummary();
  }
}
