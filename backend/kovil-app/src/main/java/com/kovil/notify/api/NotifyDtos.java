package com.kovil.notify.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

/**
 * Wire shapes for notification preferences and consent. Field names follow
 * packages/api/openapi.yaml.
 */
public final class NotifyDtos {

  public static final String QUIET_START = "21:00";
  public static final String QUIET_END = "08:00";
  public static final String QUIET_APPLIES_TO = "MARKETING";

  private NotifyDtos() {}

  /** Per-channel toggles. Null in a patch means "leave unchanged". */
  public record NotifyChannels(Boolean push, Boolean sms, Boolean email) {}

  public record QuietHours(String start, String end, String appliesTo) {}

  public record NotificationPreferences(
      NotifyChannels serviceChannels,
      NotifyChannels marketingChannels,
      boolean marketingConsented,
      boolean chatEnabled,
      boolean communityEnabled,
      QuietHours quietHours) {}

  /** Null topic flags in a patch mean "leave unchanged". */
  public record NotificationPreferencesPatch(
      NotifyChannels serviceChannels,
      NotifyChannels marketingChannels,
      Boolean chatEnabled,
      Boolean communityEnabled) {}

  public record Consent(
      String kind, String version, String channel, Instant grantedAt, Instant withdrawnAt) {}

  public record ConsentList(List<Consent> items) {}

  public record MarketingConsentUpdate(
      @NotNull Boolean granted,
      @NotBlank @Size(max = 32) String version,
      @Pattern(regexp = "WEB|APP") String channel) {}
}
