package com.kovil.notify.api;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Wire shapes for the per-install push token registry. */
public final class PushTokenDtos {

  private PushTokenDtos() {}

  public record Registration(
      @NotNull
          @Size(max = 220)
          @Pattern(regexp = "^(Exponent|Expo)PushToken\\[[A-Za-z0-9_-]{1,200}\\]$")
          String token,
      @NotNull @Pattern(regexp = "IOS|ANDROID") String platform,
      @Pattern(regexp = "^[a-z]{2}(-[A-Za-z]{2,4})?$") String locale) {}

  public record Registered(long id) {}
}
