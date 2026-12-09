package com.kovil.seller.internal;

import com.kovil.seller.api.SellerDtos;
import com.kovil.seller.api.SellerDtos.ApplicationDraft;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Field rules from the contract (SellerApplicationDraft). Throws VALIDATION_FAILED on the first
 * breach.
 */
final class SellerDraftValidator {

  private static final Set<String> BUSINESS_TYPES = Set.of("INDIVIDUAL", "CORP");
  private static final int MAX_NAME = 100;
  private static final int MAX_SALES_REG = 40;
  private static final int MAX_CONTACT = 255;
  private static final int MAX_ROAD = 200;
  private static final Set<String> INTEGRATIONS = Set.of("SABANGNET", "NONE", "OTHER");

  /** Digits with optional leading plus, spaces and hyphens; 8 to 20 characters. */
  private static final Pattern PHONE = Pattern.compile("\\+?[0-9][0-9 -]{7,19}");

  private SellerDraftValidator() {}

  static void validate(ApplicationDraft draft) {
    if (draft == null) {
      throw SellerErrors.invalid("body required");
    }
    require(BUSINESS_TYPES.contains(draft.businessType()), "businessType");
    requireText(draft.displayName(), MAX_NAME, "displayName");
    require(RegNoValidator.isValid(draft.regNo()), "regNo");
    requireText(draft.salesRegNo(), MAX_SALES_REG, "salesRegNo");
    require(
        draft.contactPhone() != null && PHONE.matcher(draft.contactPhone()).matches(),
        "contactPhone");
    require(
        draft.integrationSolution() == null || INTEGRATIONS.contains(draft.integrationSolution()),
        "integrationSolution");
    requireText(draft.representative(), MAX_NAME, "representative");
    requireText(draft.contact(), MAX_CONTACT, "contact");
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
