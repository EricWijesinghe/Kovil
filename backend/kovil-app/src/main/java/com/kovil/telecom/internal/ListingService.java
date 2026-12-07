package com.kovil.telecom.internal;

import com.kovil.telecom.api.TelecomDtos;
import com.kovil.telecom.api.TelecomDtos.Applicant;
import com.kovil.telecom.api.TelecomDtos.ListingView;
import com.kovil.telecom.api.TelecomDtos.ProductKind;
import java.util.List;
import org.springframework.stereotype.Service;

/** Compare-screen listings with per-applicant eligibility. Fulfilment is always PARTNER. */
@Service
public class ListingService {

  static final String FULFILLMENT_PARTNER = "PARTNER";

  private final ListingRepository listings;

  public ListingService(ListingRepository listings) {
    this.listings = listings;
  }

  public List<ListingView> publicListings(Applicant applicant) {
    if (applicant != null && !applicant.visaType().matches(TelecomDtos.VISA_PATTERN)) {
      throw TelecomErrors.invalidVisa();
    }
    return listings.findPublic().stream().map(row -> view(row, applicant)).toList();
  }

  ListingView view(ListingRow row, Applicant applicant) {
    List<String> reasons = applicant == null ? null : Eligibility.reasons(row, applicant);
    return new ListingView(
        row.id(),
        row.partnerCode(),
        row.partnerName(),
        row.sku(),
        ProductKind.valueOf(row.productKind()),
        FULFILLMENT_PARTNER,
        row.title(),
        row.dataMb(),
        row.validityDays(),
        row.priceKrw(),
        row.activationMinutes(),
        reasons == null ? null : reasons.isEmpty(),
        reasons);
  }
}
