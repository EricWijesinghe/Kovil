package com.kovil.notify.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Wire shapes for installed-PWA web push (PushSubscription.toJSON() on the client). */
public final class WebPushDtos {

  private WebPushDtos() {}

  private static final String B64URL = "^[A-Za-z0-9_-]+$";

  public record Keys(
      @NotNull @Size(min = 80, max = 100) @Pattern(regexp = B64URL) String p256dh,
      @NotNull @Size(min = 16, max = 32) @Pattern(regexp = B64URL) String auth) {}

  public record Subscribe(
      @NotNull @Size(max = 1024) @Pattern(regexp = "^https://.+") String endpoint,
      @NotNull @Valid Keys keys,
      @Pattern(regexp = "^[a-z]{2}(-[A-Za-z]{2,4})?$") String locale) {}

  public record Subscribed(long id) {}

  /** publicKey is null when web push is not configured; the client then keeps email alerts. */
  public record PublicKey(String publicKey) {}
}
