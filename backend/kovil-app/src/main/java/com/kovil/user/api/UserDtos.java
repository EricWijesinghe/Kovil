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

  /** E.164, the form the phone is stored in. */
  static final String PHONE_PATTERN = "^\\+[1-9][0-9]{7,14}$";

  private UserDtos() {}

  public record Me(UUID id, String name, String locale, List<Role> roles) {}

  public record MeUpdate(@NotBlank @Size(max = 100) String name) {}

  public record PhoneUpdate(@NotNull @Pattern(regexp = PHONE_PATTERN) String phone) {}

  /** signupMethod is KAKAO, EMAIL or PHONE; email and phone are null when not on file. */
  public record Profile(String name, String email, String phone, String signupMethod) {}

  public record LocaleUpdate(@NotNull @Pattern(regexp = LOCALE_PATTERN) String locale) {}

  public record Roles(List<Role> roles) {}

  public record UserStatusUpdate(@NotNull UserStatus status) {}

  public record PiiRevealRequest(@NotBlank @Size(max = 500) String reason) {}

  public record ContactReveal(String email, String phone) {}

  public static Me toMe(UserAccount account) {
    return new Me(
        account.publicId(),
        account.displayName(),
        account.locale(),
        account.roles().stream().sorted().toList());
  }
}
