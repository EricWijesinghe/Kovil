package com.kovil.address.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/** Request and response bodies for the address endpoints. */
public final class AddressDtos {

  /** Korean mobile (0 or +82 prefix) or any international number in E.164 form. */
  public static final String PHONE_REGEX = "^(0|\\+82)1[016-9][0-9]{7,8}$|^\\+[1-9][0-9]{6,14}$";

  private AddressDtos() {}

  /**
   * Full address as entered. KR needs roadAddressKo and a 5-digit postal code; others need
   * roadAddressEn.
   */
  public record AddressRequest(
      @NotBlank @Size(max = 100) String recipient,
      @NotBlank @Pattern(regexp = PHONE_REGEX) String phone,
      @NotBlank @Pattern(regexp = "^[A-Z]{2}$") String countryCode,
      @NotBlank @Size(max = 12) String postalCode,
      @Size(max = 300) String roadAddressKo,
      @Size(max = 300) String roadAddressEn,
      @NotBlank @Size(max = 200) String detail,
      boolean isDefault) {}

  public record AddressView(
      UUID id,
      String recipient,
      String phone,
      String countryCode,
      String postalCode,
      String roadAddressKo,
      String roadAddressEn,
      String detail,
      boolean isDefault) {}

  public record CandidateView(
      String roadAddress, String jibunAddress, String zipCode, String admCode) {}
}
