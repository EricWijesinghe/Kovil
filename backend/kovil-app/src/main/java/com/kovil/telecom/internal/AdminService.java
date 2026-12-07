package com.kovil.telecom.internal;

import com.kovil.shared.crypto.FieldCipher;
import com.kovil.shared.id.Ids;
import com.kovil.telecom.api.TelecomDtos.CommissionSummary;
import com.kovil.telecom.api.TelecomDtos.ListingCreateRequest;
import com.kovil.telecom.api.TelecomDtos.ListingView;
import com.kovil.telecom.api.TelecomDtos.PartnerConfigRequest;
import com.kovil.telecom.api.TelecomDtos.PartnerView;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Staff configuration: partner handoff and secret, listings, activation and the commission view.
 */
@Service
public class AdminService {

  private final PartnerRepository partners;
  private final ListingRepository listings;
  private final CommissionRepository commissions;
  private final ListingService listingService;
  private final FieldCipher cipher;

  public AdminService(
      PartnerRepository partners,
      ListingRepository listings,
      CommissionRepository commissions,
      ListingService listingService,
      FieldCipher cipher) {
    this.partners = partners;
    this.listings = listings;
    this.commissions = commissions;
    this.listingService = listingService;
    this.cipher = cipher;
  }

  /** Enabling requires both a handoff URL and a webhook secret, stored or supplied now. */
  public PartnerView configure(String code, PartnerConfigRequest body) {
    PartnerRow current = partner(code);
    byte[] secretEnc = body.webhookSecret() == null ? null : cipher.encrypt(body.webhookSecret());
    boolean enabled = body.enabled() == null ? current.enabled() : body.enabled();
    boolean hasUrl = body.handoffUrl() != null || current.handoffUrl() != null;
    boolean hasSecret = secretEnc != null || current.webhookSecretEnc() != null;
    if (enabled && !(hasUrl && hasSecret)) {
      throw TelecomErrors.partnerNotConfigured();
    }
    partners.update(current.id(), body.enabled(), body.handoffUrl(), secretEnc);
    return view(partner(code));
  }

  public ListingView createListing(String code, ListingCreateRequest body) {
    PartnerRow partner = partner(code);
    if (body.commissionKrw() > body.cpaCapKrw()) {
      throw TelecomErrors.commissionAboveCap();
    }
    UUID id = Ids.newUuidV7();
    listings.insert(id, partner.id(), toNewListing(body));
    return listingService.view(
        listings.findById(id).orElseThrow(TelecomErrors::listingNotFound), null);
  }

  public void setListingActive(UUID id, boolean active) {
    listings.findById(id).orElseThrow(TelecomErrors::listingNotFound);
    listings.setActive(id, active);
  }

  public List<CommissionSummary> commissionSummary() {
    return commissions.openBalances();
  }

  private PartnerRow partner(String code) {
    return partners.findByCode(code).orElseThrow(TelecomErrors::partnerNotFound);
  }

  private static PartnerView view(PartnerRow row) {
    return new PartnerView(
        row.code(),
        row.name(),
        row.enabled(),
        row.handoffUrl() != null,
        row.webhookSecretEnc() != null);
  }

  private static ListingRepository.NewListing toNewListing(ListingCreateRequest body) {
    String visas =
        body.allowedVisaTypes() == null || body.allowedVisaTypes().isEmpty()
            ? null
            : String.join(",", body.allowedVisaTypes());
    return new ListingRepository.NewListing(
        body.sku(),
        body.productKind().name(),
        body.title(),
        body.dataMb(),
        body.validityDays(),
        body.priceKrw(),
        body.activationMinutes(),
        visas,
        body.minStayDays(),
        body.arcRequired(),
        body.commissionKrw(),
        body.cpaCapKrw());
  }
}
