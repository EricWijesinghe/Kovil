package com.kovil.seller.internal;

import com.kovil.seller.api.SellerDtos;
import com.kovil.seller.api.SellerDtos.ApplicationDraft;
import java.util.Set;

/**
 * Field rules from the contract (SellerApplicationDraft). Throws VALIDATION_FAILED on the first
 * breach.
 */
final class SellerDraftValidator {

  private static final Set<String> BUSINESS_TYPES = Set.of("INDIVIDUAL", "CORP");
  private static final int MAX_NAME = 100;
  private static final int MAX_SALES_REG = 40;
  private static final int MAX_CONTACT = 255;
  private static final int MAX_INTEGRATION = 100;
  private static final String PHONE_PATTERN = "\\+?[0-9][0-9 -]{6,19}";
  private static final int MAX_ROAD = 200;

  private SellerDraftValidator() {}

  static void validate(ApplicationDraft draft) {
    if (draft == null) {
      throw SellerErrors.invalid("body required");
    }
    require(
        draft.businessType() != null && BUSINESS_TYPES.contains(draft.businessType()),
        "businessType");
    requireText(draft.displayName(), MAX_NAME, "displayName");
    require(RegNoValidator.isValid(draft.regNo()), "regNo");
    // Mail-order report number is required: the KB card review cannot start without it (service
    // plan S-01).
    require(
        draft.salesRegNo() != null
            && !draft.salesRegNo().isBlank()
            && draft.salesRegNo().trim().length() <= MAX_SALES_REG,
        "salesRegNo");
    requireText(draft.representative(), MAX_NAME, "representative");
    requireText(draft.contact(), MAX_CONTACT, "contact");
    require(
        draft.contactPhone() != null && draft.contactPhone().trim().matches(PHONE_PATTERN),
        "contactPhone");
    if (draft.integrationSolution() != null) {
      require(draft.integrationSolution().length() <= MAX_INTEGRATION, "integrationSolution");
    }
    validateAddress(draft.address());
  }

  private static void validateAddress(SellerDtos.Address address) {
    require(address != null, "address");
    requireText(address.road(), MAX_ROAD, "address.road");
    require(
        address.postalCode() != null && address.postalCode().matches("[0-9]{5}"),
        "address.postalCode");
    if (address.detail() != null) {
      require(address.detail().length() <= MAX_ROAD, "address.detail");
    }
  }

  private static void requireText(String value, int max, String field) {
    require(value != null && !value.isBlank() && value.length() <= max, field);
  }

  private static void require(boolean ok, String field) {
    if (!ok) {
      throw SellerErrors.invalid("invalid " + field);
    }
  }
}
