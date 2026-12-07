package com.kovil.telecom.internal;

import com.kovil.telecom.api.TelecomDtos.Applicant;
import com.kovil.telecom.api.TelecomDtos.ArcStatus;
import java.util.ArrayList;
import java.util.List;

/**
 * Pure eligibility filter over the applicant's own answers. Documents are checked by the partner.
 */
final class Eligibility {

  static final String VISA_TYPE = "VISA_TYPE";
  static final String STAY_TOO_SHORT = "STAY_TOO_SHORT";
  static final String ARC_REQUIRED = "ARC_REQUIRED";

  private Eligibility() {}

  static List<String> reasons(ListingRow listing, Applicant applicant) {
    List<String> reasons = new ArrayList<>();
    List<String> visas = listing.allowedVisas();
    if (!visas.isEmpty() && !visas.contains(applicant.visaType())) {
      reasons.add(VISA_TYPE);
    }
    if (applicant.stayDays() < listing.minStayDays()) {
      reasons.add(STAY_TOO_SHORT);
    }
    if (listing.arcRequired() && applicant.arcStatus() != ArcStatus.HOLDER) {
      reasons.add(ARC_REQUIRED);
    }
    return List.copyOf(reasons);
  }
}
