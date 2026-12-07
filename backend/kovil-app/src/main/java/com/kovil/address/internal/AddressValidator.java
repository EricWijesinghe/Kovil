package com.kovil.address.internal;

import com.kovil.address.api.AddressDtos.AddressRequest;
import com.kovil.address.api.AddressLang;
import java.util.Locale;
import java.util.regex.Pattern;

/** Business rules beyond bean validation: per-country requirements and search parameter bounds. */
final class AddressValidator {

  static final int MAX_ADDRESSES = 20;
  static final int MAX_PAGE = 100;
  static final int MAX_PAGE_SIZE = 20;
  static final int MIN_KEYWORD = 2;
  static final int MAX_KEYWORD = 100;

  private static final String KR = "KR";
  private static final Pattern KR_POSTAL = Pattern.compile("\\d{5}");

  private AddressValidator() {}

  static void checkAddress(AddressRequest r) {
    if (KR.equals(r.countryCode())) {
      if (!KR_POSTAL.matcher(r.postalCode()).matches()) {
        throw AddressErrors.invalid("KR postal code must be 5 digits");
      }
      if (blank(r.roadAddressKo())) {
        throw AddressErrors.invalid("roadAddressKo is required for KR");
      }
    } else if (blank(r.roadAddressEn())) {
      throw AddressErrors.invalid("roadAddressEn is required outside KR");
    }
  }

  static String keyword(String raw) {
    String trimmed = raw == null ? "" : raw.trim();
    if (trimmed.length() < MIN_KEYWORD || trimmed.length() > MAX_KEYWORD) {
      throw AddressErrors.invalid("q must be " + MIN_KEYWORD + ".." + MAX_KEYWORD + " characters");
    }
    return trimmed;
  }

  static AddressLang lang(String raw) {
    try {
      return AddressLang.valueOf(raw.toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException | NullPointerException e) {
      throw AddressErrors.invalid("lang must be KO or EN");
    }
  }

  static void checkPaging(int page, int size) {
    if (page < 1 || page > MAX_PAGE) {
      throw AddressErrors.invalid("page must be 1.." + MAX_PAGE);
    }
    if (size < 1 || size > MAX_PAGE_SIZE) {
      throw AddressErrors.invalid("size must be 1.." + MAX_PAGE_SIZE);
    }
  }

  private static boolean blank(String value) {
    return value == null || value.isBlank();
  }
}
