package com.kovil.notify.api;

import java.util.Collection;
import java.util.Map;

/**
 * Operational push to staff devices (KOVIL Manager). Push only: never falls back to SMS, AlimTalk
 * or email, which cost money and are not meant for internal alerts.
 */
public interface StaffPushApi {

  /**
   * Sends to every active device of each user. {@code data} rides in the Expo payload (the app only
   * opens allow-listed screens from it). Returns how many devices accepted the message; failures
   * per device are logged and skipped.
   */
  int push(Collection<Long> userIds, String title, String body, Map<String, String> data);
}
