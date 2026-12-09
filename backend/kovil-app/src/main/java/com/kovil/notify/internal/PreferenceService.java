package com.kovil.notify.internal;

import com.kovil.notify.api.NotifyDtos;
import com.kovil.notify.api.NotifyDtos.Consent;
import com.kovil.notify.api.NotifyDtos.ConsentList;
import com.kovil.notify.api.NotifyDtos.MarketingConsentUpdate;
import com.kovil.notify.api.NotifyDtos.NotificationPreferences;
import com.kovil.notify.api.NotifyDtos.NotificationPreferencesPatch;
import com.kovil.notify.api.NotifyDtos.NotifyChannels;
import com.kovil.notify.api.NotifyDtos.QuietHours;
import com.kovil.shared.error.ProblemException;
import java.util.List;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Use cases behind the notification and consent endpoints. Works on one caller at a time. */
@Service
public class PreferenceService {

  static final String DEFAULT_CHANNEL = "WEB";
  static final String MARKETING_CONSENT_REQUIRED = "MARKETING_CONSENT_REQUIRED";

  private final PreferenceRepository preferences;
  private final ConsentRegistry consents;

  PreferenceService(PreferenceRepository preferences, ConsentRegistry consents) {
    this.preferences = preferences;
    this.consents = consents;
  }

  @Transactional(readOnly = true)
  public NotificationPreferences preferences(long userId) {
    return view(userId, preferences.get(userId));
  }

  @Transactional
  public NotificationPreferences update(long userId, NotificationPreferencesPatch patch) {
    Preferences current = preferences.get(userId);
    NotifyChannels marketing = nullToEmpty(patch.marketingChannels());
    if (Boolean.TRUE.equals(marketing.sms()) && !consents.marketingGranted(userId)) {
      throw new ProblemException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          MARKETING_CONSENT_REQUIRED,
          "SMS for marketing needs 광고성 정보 수신 동의 first");
    }
    Preferences next =
        new Preferences(
            merge(current.service(), nullToEmpty(patch.serviceChannels())),
            merge(current.marketing(), marketing),
            mergeTopics(current.topics(), patch));
    preferences.save(userId, next);
    return view(userId, next);
  }

  @Transactional(readOnly = true)
  public ConsentList consents(long userId) {
    List<Consent> items = consents.history(userId).stream().map(PreferenceService::toDto).toList();
    return new ConsentList(items);
  }

  @Transactional
  public Consent setMarketing(long userId, MarketingConsentUpdate body) {
    String channel = Objects.requireNonNullElse(body.channel(), DEFAULT_CHANNEL);
    consents.setMarketing(userId, body.granted(), body.version(), channel);
    return consents.history(userId).stream()
        .filter(c -> ConsentRegistry.MARKETING.equals(c.kind()))
        .reduce((first, second) -> second)
        .map(PreferenceService::toDto)
        .orElseThrow();
  }

  private NotificationPreferences view(long userId, Preferences prefs) {
    return new NotificationPreferences(
        toDto(prefs.service()),
        toDto(prefs.marketing()),
        consents.marketingGranted(userId),
        prefs.topics().chat(),
        prefs.topics().community(),
        new QuietHours(NotifyDtos.QUIET_START, NotifyDtos.QUIET_END, NotifyDtos.QUIET_APPLIES_TO));
  }

  static Preferences.Toggles merge(Preferences.Toggles current, NotifyChannels patch) {
    return new Preferences.Toggles(
        Objects.requireNonNullElse(patch.push(), current.push()),
        Objects.requireNonNullElse(patch.sms(), current.sms()),
        Objects.requireNonNullElse(patch.email(), current.email()));
  }

  static Preferences.Topics mergeTopics(
      Preferences.Topics current, NotificationPreferencesPatch patch) {
    return new Preferences.Topics(
        Objects.requireNonNullElse(patch.chatEnabled(), current.chat()),
        Objects.requireNonNullElse(patch.communityEnabled(), current.community()));
  }

  private static NotifyChannels nullToEmpty(NotifyChannels channels) {
    return channels == null ? new NotifyChannels(null, null, null) : channels;
  }

  private static NotifyChannels toDto(Preferences.Toggles t) {
    return new NotifyChannels(t.push(), t.sms(), t.email());
  }

  private static Consent toDto(ConsentRecord c) {
    return new Consent(c.kind(), c.version(), c.channel(), c.grantedAt(), c.withdrawnAt());
  }
}
