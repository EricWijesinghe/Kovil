package com.kovil.user.api;

import com.kovil.shared.security.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/** Wire shapes for the user module. Field names follow packages/api/openapi.yaml. */
public final class UserDtos {

  static final String LOCALE_PATTERN = "^[a-z]{2}(-[A-Z]{2})?$";

  private UserDtos() {}

  /** nationality is the declared ISO alpha-2 code, null when unset. */
  public record Me(UUID id, String name, String locale, List<Role> roles, String nationality) {}

  public record NationalityUpdate(@Size(max = 8) String nationality) {}

  public record MeUpdate(@NotBlank @Size(max = 100) String name) {}

  public record LocaleUpdate(@NotNull @Pattern(regexp = LOCALE_PATTERN) String locale) {}

  public record Roles(List<Role> roles) {}

  public record UserStatusUpdate(@NotNull UserStatus status) {}

  public record PiiRevealRequest(@NotBlank @Size(max = 500) String reason) {}

  public record ContactReveal(String email, String phone) {}

  /**
   * Own account details for the account screen. The phone is masked (only the last four digits are
   * shown); full decryption stays limited to step-up OTP delivery.
   */
  public record AccountProfile(String signUpMethod, String maskedPhone) {

    private static final int VISIBLE_DIGITS = 4;

    /** KAKAO when linked to Kakao, else EMAIL when an email is on file, else PHONE. */
    public static String signUpMethod(boolean kakao, boolean hasEmail) {
      if (kakao) {
        return "KAKAO";
      }
      return hasEmail ? "EMAIL" : "PHONE";
    }

    /** Hides every digit except the last four. Null when no phone is on file. */
    public static String maskPhone(String phone) {
      if (phone == null) {
        return null;
      }
      int visibleFrom = phone.replaceAll("\\D", "").length() - VISIBLE_DIGITS;
      StringBuilder out = new StringBuilder(phone.length());
      int seen = 0;
      for (char c : phone.toCharArray()) {
        if (Character.isDigit(c)) {
          out.append(seen++ < visibleFrom ? '*' : c);
        } else {
          out.append(c);
        }
      }
      return out.toString();
    }
  }

  public static Me toMe(UserAccount account, String nationality) {
    return new Me(
        account.publicId(),
        account.displayName(),
        account.locale(),
        account.roles().stream().sorted().toList(),
        nationality);
  }
}
